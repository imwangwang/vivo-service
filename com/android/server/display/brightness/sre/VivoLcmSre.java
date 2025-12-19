package com.android.server.display.brightness.sre;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.callback.ILcmBrightnessCallback;
import com.android.server.display.common.callback.ILightSensorCallback;
import com.android.server.display.common.callback.ILowPowerCallback;
import com.android.server.display.common.callback.ITempCallback;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoLowPower;
import com.android.server.display.common.utils.VivoTemperature;
import com.android.server.display.common.utils.VivoWindowGrayState;
import java.util.ArrayList;
import java.util.Iterator;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.VivoFrameworkFactory;
import vivo.app.pem.AbsVivoEventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmSre implements ITempCallback, ILowPowerCallback, PackageActivityListener, ILightSensorCallback, IVivoDisplayStateCallback, IBrightnessCallback, IGrayTrackerCallBack {
    public static final int BACK_DISPLAY = 1;
    private static final int EXIT_BRIGHTNESS_CALLBACK = 1;
    private static final int INIT_BRIGHTNESS_CALLBACK = 0;
    public static final int MAIN_DISPLAY = 0;
    private static final int MSG_ALARM_CHANGE = 5;
    private static final int MSG_ALARM_TIME_LIMIT = 13;
    private static final int MSG_BETTERY_CHANGE = 6;
    private static final int MSG_BETTERY_TEMPERATURE_CHANGE = 7;
    private static final int MSG_BL_NODE_DIMMING = 4;
    private static final int MSG_BOARD_TEMPERATURE_CHANGE = 31;
    private static final int MSG_BRIGHTNESS_CALLBACK_CHANGE = 3;
    private static final int MSG_BRIGHTNESS_STATUS_CHANGE = 34;
    private static final int MSG_DISPLAY_STATE_CHANGE = 36;
    private static final int MSG_FINAL_BRIGHTNESS_CHANGE = 35;
    private static final int MSG_FORE_PACKAGE_CHANGE = 16;
    private static final int MSG_HBM_BACK_LEVEL = 18;
    private static final int MSG_HBM_LEVEL = 17;
    private static final int MSG_HBM_LIMIT = 9;
    private static final int MSG_HDR_STATE_CHANGE = 37;
    private static final int MSG_INIT_SRE_DISPLAY = 1;
    private static final int MSG_LOW_POWER_CHANGE = 33;
    private static final int MSG_LTM_LIMIT = 10;
    private static final int MSG_LTM_TEST = 25;
    private static final int MSG_LUX_CHANGE = 2;
    private static final int MSG_PULSE_CHANGE = 38;
    private static final int MSG_SAMPLE_COMPONET_CHANGE = 8;
    private static final int MSG_SET_BACK_MAX_HBM_BRIGHTNESS = 22;
    private static final int MSG_SET_MAX_HBM_BRIGHTNESS = 21;
    private static final int MSG_SHELL_TEMPERATURE_CHANGE = 32;
    private static final int MSG_SRE_BACK_LEVEL = 20;
    private static final int MSG_SRE_LEVEL = 19;
    private static final int MSG_SRE_LIMIT = 11;
    private static final int SRE_DEFAULT_LIMIT_TIME = 10;
    private static final String TAG = "VivoLcmSre";
    private static final int TEMPERATURE_MAX = 43;
    public static final String VIVO_ALARM_TIME_LIMIT = "vivo_alarm_time_limit";
    public static final String VIVO_DC_PULSE_SETTING = "vivo_dc_18_pulse_state";
    public static final String VIVO_HBM_BACK_LEVEL = "vivo_hbm_back_level";
    public static final String VIVO_HBM_LEVEL = "vivo_hbm_level";
    public static final String VIVO_LTM_LIMIT = "vivo_ltm_limit";
    public static final String VIVO_LTM_TEST = "vivo_ltm_test";
    public static final String VIVO_MAX_HBM_LIMIT = "vivo_max_hbm_limit";
    public static final String VIVO_SET_BACK_MAX_HBM_BRIGHTNESS = "vivo_set_back_max_hbm_brightness";
    public static final String VIVO_SET_MAX_HBM_BRIGHTNESS = "vivo_set_max_hbm_brightness";
    public static final String VIVO_SRE_BACK_LEVEL = "vivo_sre_back_level";
    public static final String VIVO_SRE_LEVEL = "vivo_sre_level";
    public static final String VIVO_SRE_LIMIT = "vivo_sre_limit";
    private final Context mContext;
    private SreHandler mSreHandler;
    private HandlerThread mSreThread;
    protected static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.SRE_DEBUG, true);
    private static final boolean mDisableSre = LcmProperty.getBoolean(LcmProperty.DISABLE_SRE);
    private static final boolean mEnableSre = LcmProperty.getBoolean(LcmProperty.ENABLE_SRE);
    private static volatile VivoLcmSre mVivoLcmSre = null;
    private static String mPanelType = LcmProperty.getString(LcmProperty.PANEL_TYPE).toLowerCase();
    private static AbsVivoEventManager mVivoEventManager = null;
    private boolean mDoubleScreen = false;
    private JSONObject mLcmSreConfig = null;
    private int mInitResult = -2;
    private ContentObserver mContentObserver = null;
    private int mLtmStartLux = 10000;
    private VivoLtmController mVivoLtmController = null;
    private SreAlarmRecevier mSreAlarmRecevier = null;
    private boolean[] mTimerSupport = {false, false};
    private AlarmManager mAlarm = null;
    private IntentFilter mFilter = null;
    private int mMaxSensorLightLux = 29900;
    private int mLastLux = 0;
    private Object mLuxLock = new Object();
    private int mUpLuxDelay = 2000;
    private int mDownLuxDelay = 3000;
    private boolean mLowPower = false;
    private VivoWindowGrayState mVivoWindowGrayState = null;
    private int mGrayLux = -1;
    private ArrayList<Integer> mCpuList = null;
    private long[] mCpuMaxFreq = null;
    private int mLastPulseLevel = -1;
    private ApplicationPackageObserver mAppObserver = null;
    private String mLastPacakageName = null;
    private boolean mHighTemp = false;
    private boolean mShellTempSupport = false;
    private LcmSensorManager mLcmSensorManager = null;
    private VivoTemperature mVivoTemperature = null;
    private VivoLowPower mVivoLowPower = null;
    private VivoDisplayState mVivoDisplayStateManager = null;
    protected boolean mTestState = false;
    private VivoLcmSreDisplay[] mVivoLcmSreDisplay = null;

    private VivoLcmSre(Context context) {
        VSlog.d(TAG, "create VivoLcmSre");
        this.mContext = context;
        init();
    }

    public static VivoLcmSre getInstance(Context context) {
        if (mVivoLcmSre == null) {
            synchronized (VivoLcmSre.class) {
                if (mVivoLcmSre == null) {
                    mVivoLcmSre = new VivoLcmSre(context);
                }
            }
        }
        if (mVivoLcmSre == null) {
            VSlog.e(TAG, "getInstance mVivoLcmSre is null");
        }
        return mVivoLcmSre;
    }

    public static synchronized VivoLcmSre getExistInstance() {
        return mVivoLcmSre;
    }

    private void init() {
        if (this.mContext == null || mDisableSre) {
            if (this.mContext == null) {
                VSlog.e(TAG, "mAppContext is null");
            }
            if (mDisableSre) {
                VSlog.d(TAG, "force disable sre");
            }
            this.mInitResult = -1;
            return;
        }
        startSreThread();
        this.mAlarm = (AlarmManager) this.mContext.getSystemService("alarm");
        this.mSreAlarmRecevier = new SreAlarmRecevier();
        this.mFilter = new IntentFilter();
        this.mLcmSensorManager = LcmSensorManager.getInstance(this.mContext);
        if (this.mLcmSensorManager == null) {
            VSlog.e(TAG, "mLcmSensorManager is null");
            return;
        }
        mVivoEventManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoEventManager((Context) null);
        this.mVivoLtmController = VivoLtmController.getInstance(this.mContext);
        if (this.mVivoLtmController == null) {
            VSlog.e(TAG, "mVivoLtmController is null");
            return;
        }
        boolean z = false;
        this.mVivoLtmController.registUserInfo(0, TAG);
        if (this.mVivoLtmController.isAvailable()) {
            enableLightSensor(false);
        }
        this.mVivoDisplayStateManager = VivoDisplayState.getInstance();
        this.mVivoTemperature = VivoTemperature.getInstance(this.mContext);
        if (this.mVivoTemperature.isShellTempSupport() && LcmFeature.mHbmPolicyShellTmp) {
            z = true;
        }
        this.mShellTempSupport = z;
        this.mVivoLowPower = VivoLowPower.getInstance(this.mContext);
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        if (LcmFeature.mHbmPolicyPeak) {
            this.mVivoWindowGrayState = VivoWindowGrayState.getInstance();
        }
        int initSreDisplayState = initSreDisplay();
        if (initSreDisplayState < 0) {
            this.mInitResult = -1;
        }
    }

    public int deInit() {
        int iRet = 0;
        if (this.mInitResult != 0) {
            return this.mInitResult;
        }
        unregistSreObservers();
        VivoTemperature.unregisterTempListener(this);
        VivoLowPower.unregisterLowPowerListener(this);
        VivoDisplayState.unregisterDisplayStateListener(this);
        this.mAppObserver.unregisterListener(this);
        disableLightSensor();
        if (this.mSreThread != null) {
            this.mSreThread.quitSafely();
            try {
                this.mSreThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
                VivoLcmUtils.printStackTrace(e);
                iRet = -1;
            }
            this.mSreThread = null;
        }
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].disableSre();
        }
        VivoBrightness.unregisterBrightnessListener(this);
        if (this.mVivoLtmController != null) {
            this.mVivoLtmController.unregistUserInfo(0);
        }
        return iRet;
    }

    private int initSreDisplay() {
        if (this.mSreHandler != null) {
            this.mSreHandler.sendEmptyMessage(1);
            return 0;
        }
        return -1;
    }

    class BrightnessCallbackInfo {
        public IBinder displayToken;
        public ILcmBrightnessCallback lcmBrightnessCallback;

        BrightnessCallbackInfo() {
        }
    }

    public void registerLcmBrightnessCallback(IBinder displayToken, ILcmBrightnessCallback sreLcmBrightnessCallBack) {
        int displayId;
        if (!LcmFeature.mSupportBrUnifiedMapping || this.mSreHandler == null || (displayId = VivoDisplayEvent.getDisplayIdByToken(displayToken)) < 0) {
            return;
        }
        BrightnessCallbackInfo brightnessCallbackInfo = new BrightnessCallbackInfo();
        brightnessCallbackInfo.displayToken = displayToken;
        brightnessCallbackInfo.lcmBrightnessCallback = sreLcmBrightnessCallBack;
        Message message = this.mSreHandler.obtainMessage();
        message.what = 3;
        message.arg1 = displayId;
        message.arg2 = 0;
        message.obj = brightnessCallbackInfo;
        this.mSreHandler.sendMessage(message);
    }

    public void unregisterLcmBrightnessCallback(IBinder displayToken) {
        int displayId;
        if (!LcmFeature.mSupportBrUnifiedMapping || this.mSreHandler == null || (displayId = VivoDisplayEvent.getDisplayIdByToken(displayToken)) < 0) {
            return;
        }
        Message message = this.mSreHandler.obtainMessage();
        message.what = 3;
        message.arg1 = displayId;
        message.arg2 = 1;
        this.mSreHandler.sendMessage(message);
    }

    private void startSreThread() {
        this.mSreThread = new HandlerThread(TAG);
        if (this.mSreThread != null) {
            this.mSreThread.start();
            this.mSreHandler = new SreHandler(this.mSreThread.getLooper());
        }
    }

    private void updateLuxTable() {
        Sensor sAmbientSensor = this.mLcmSensorManager.getAmbientSensor();
        if (sAmbientSensor == null) {
            VSlog.e(TAG, "AmbientSensor not support");
            return;
        }
        float fAmbientMaxLightLux = sAmbientSensor.getMaximumRange();
        VSlog.d(TAG, "AmbientSensor support maxLightLux=" + fAmbientMaxLightLux);
        this.mMaxSensorLightLux = (int) fAmbientMaxLightLux;
        int maxLightLuxLevel = 10000;
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].updateLuxTable(this.mMaxSensorLightLux);
            maxLightLuxLevel = this.mVivoLcmSreDisplay[i].getMaxLightLuxLevel() < maxLightLuxLevel ? this.mVivoLcmSreDisplay[i].getMaxLightLuxLevel() : maxLightLuxLevel;
        }
        if (maxLightLuxLevel < 10000) {
            this.mLtmStartLux = maxLightLuxLevel;
        }
        if (this.mVivoLtmController != null) {
            this.mVivoLtmController.setLtmStartLux(this.mLtmStartLux);
        }
        VSlog.d(TAG, "Init mLtmStartLux to " + this.mLtmStartLux + " maxLightLuxLevel=" + maxLightLuxLevel);
    }

    private void initPulseStatus() {
        if (LcmFeature.mSupportDcPulseSetting) {
            int defaultPulseState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_state", -1, -2);
            if (defaultPulseState < 0) {
                defaultPulseState = LcmFeature.mDcPulseDefaultState;
            }
            int pulseLevel = defaultPulseState > 0 ? 18 : 1;
            onPulseLevelChanged(pulseLevel);
            VSlog.d(TAG, "initPulseStatus pulseLevel=" + pulseLevel + " defaultPulseState=" + defaultPulseState);
        }
    }

    private void initCpuInfo() throws NumberFormatException {
        try {
            String presentCpus = VivoLcmUtils.readKernelNode(LcmContext.CPU_PRESENT_PATH);
            if (presentCpus != null && !presentCpus.isEmpty()) {
                String[] cpuRanges = presentCpus.split("-");
                this.mCpuList = new ArrayList<>();
                if (cpuRanges != null && cpuRanges.length > 0) {
                    int startCpu = Integer.parseInt(cpuRanges[0]);
                    int endCpu = Integer.parseInt(cpuRanges[cpuRanges.length - 1]);
                    for (int i = startCpu; i <= endCpu; i++) {
                        this.mCpuList.add(Integer.valueOf(i));
                    }
                }
                this.mCpuMaxFreq = new long[this.mCpuList.size()];
                Iterator<Integer> it = this.mCpuList.iterator();
                while (it.hasNext()) {
                    int cpu = it.next().intValue();
                    String path = String.format("/sys/devices/system/cpu/cpu%d/cpufreq/scaling_available_frequencies", Integer.valueOf(cpu));
                    String content = VivoLcmUtils.readKernelNode(path);
                    if (content != null && !content.isEmpty()) {
                        String[] availFreqs = content.split(" ");
                        this.mCpuMaxFreq[cpu] = Long.parseLong(availFreqs[availFreqs.length - 1]);
                        VSlog.d(TAG, " initCpuInfo cpu=" + cpu + " maxFreq=" + this.mCpuMaxFreq[cpu]);
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, " failed to init cpu info, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String msgToString(int msg) {
        switch (msg) {
            case 1:
                return "MSG_INIT_SRE_DISPLAY";
            case 2:
                return "MSG_LUX_CHANGE";
            case 3:
                return "MSG_BRIGHTNESS_CALLBACK_CHANGE";
            case 4:
                return "MSG_BL_NODE_DIMMING";
            case 5:
                return "MSG_ALARM_CHANGE";
            case 6:
                return "MSG_BETTERY_CHANGE";
            case 7:
                return "MSG_BETTERY_TEMPERATURE_CHANGE";
            case 8:
                return "MSG_SAMPLE_COMPONET_CHANGE";
            case 9:
                return "MSG_HBM_LIMIT";
            case 10:
                return "MSG_LTM_LIMIT";
            case 11:
                return "MSG_SRE_LIMIT";
            case 12:
            case 14:
            case 15:
            case 23:
            case 24:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            default:
                return "unkown";
            case 13:
                return "MSG_ALARM_TIME_LIMIT";
            case 16:
                return "MSG_FORE_PACKAGE_CHANGE";
            case 17:
                return "MSG_HBM_LEVEL";
            case 18:
                return "MSG_HBM_BACK_LEVEL";
            case 19:
                return "MSG_SRE_LEVEL";
            case 20:
                return "MSG_SRE_BACK_LEVEL";
            case 21:
                return "MSG_SET_MAX_HBM_BRIGHTNESS";
            case 22:
                return "MSG_SET_BACK_MAX_HBM_BRIGHTNESS";
            case 25:
                return "MSG_LTM_TEST";
            case 31:
                return "MSG_BOARD_TEMPERATURE_CHANGE";
            case 32:
                return "MSG_SHELL_TEMPERATURE_CHANGE";
            case 33:
                return "MSG_LOW_POWER_CHANGE";
            case 34:
                return "MSG_BRIGHTNESS_STATUS_CHANGE";
            case 35:
                return "MSG_FINAL_BRIGHTNESS_CHANGE";
            case 36:
                return "MSG_DISPLAY_STATE_CHANGE";
            case 37:
                return "MSG_HDR_STATE_CHANGE";
            case 38:
                return "MSG_PULSE_CHANGE";
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int brightness) {
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            onSensorBrightnessChanged(display, brightness);
        } else {
            onFinalBrightnessChanged(display, brightness);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double brightnessNit) {
    }

    public void onSensorBrightnessChanged(int display, int brightness) {
        boolean brightnessStatusChanged = false;
        if (this.mInitResult != 0 || this.mVivoLcmSreDisplay == null) {
            return;
        }
        if (!this.mDoubleScreen && display > 0) {
            return;
        }
        if (this.mVivoLcmSreDisplay[display] != null) {
            brightnessStatusChanged = this.mVivoLcmSreDisplay[display].updateDisplaySensorBrightness(brightness);
        }
        if (this.mSreHandler != null && brightnessStatusChanged) {
            this.mSreHandler.removeMessages(34);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 34;
            msg.arg1 = display;
            msg.arg2 = brightness;
            this.mSreHandler.sendMessage(msg);
        }
    }

    private void onFinalBrightnessChanged(int display, int brightness) {
        if (this.mInitResult != 0 || this.mVivoLcmSreDisplay == null) {
            return;
        }
        if ((this.mDoubleScreen || display <= 0) && this.mSreHandler != null) {
            this.mSreHandler.removeMessages(35);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 35;
            msg.arg1 = display;
            msg.arg2 = brightness;
            this.mSreHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int display, int state) {
        boolean displayStateChanged = false;
        int displayId = 0;
        if (this.mInitResult != 0 || this.mVivoLcmSreDisplay == null) {
            return;
        }
        if (!this.mDoubleScreen && display > 0) {
            return;
        }
        if (display == 4096 || display == 1) {
            displayId = 1;
        }
        if (this.mVivoLcmSreDisplay[displayId] != null) {
            displayStateChanged = this.mVivoLcmSreDisplay[displayId].updateDisplayState(state);
        }
        if (this.mSreHandler != null && displayStateChanged) {
            clearSreMsg();
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 36;
            msg.arg1 = displayId;
            msg.arg2 = state;
            this.mSreHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.ILightSensorCallback
    public void onLightSensorChanged(SensorEvent event) {
        synchronized (this.mLuxLock) {
            int iLightLux = (int) event.values[0];
            if (this.mLastLux != iLightLux) {
                VSlog.d(TAG, "onSensorChanged new lux=" + iLightLux);
                if (this.mLastLux == 0 || this.mTestState) {
                    sendLuxMsg(iLightLux, 0);
                } else {
                    int delay = this.mLastLux < iLightLux ? this.mUpLuxDelay : this.mDownLuxDelay;
                    sendLuxMsg(iLightLux, delay);
                }
                this.mLastLux = iLightLux;
            }
        }
    }

    private void sendLuxMsg(int lux, int delay) {
        if (this.mSreHandler != null) {
            VSlog.d(TAG, "sendLuxMsg lux=" + lux);
            this.mSreHandler.removeMessages(2);
            Message message = this.mSreHandler.obtainMessage();
            message.obj = Integer.valueOf(lux);
            message.what = 2;
            this.mSreHandler.sendMessageDelayed(message, delay);
        }
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public void onBoardTemperatureChanged(int temperature) {
        VSlog.d(TAG, "onBoardTemperatureChanged temperature=" + temperature);
        if (this.mSreHandler != null && !this.mShellTempSupport) {
            this.mSreHandler.removeMessages(31);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 31;
            msg.obj = Integer.valueOf(temperature);
            this.mSreHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public void onShellTemperatureChanged(int temperature) {
        VSlog.d(TAG, "onShellTemperatureChanged temperature=" + temperature);
        if (this.mSreHandler != null && this.mShellTempSupport) {
            this.mSreHandler.removeMessages(32);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 32;
            msg.obj = Integer.valueOf(temperature);
            this.mSreHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public boolean needCheckTemperature() {
        return true;
    }

    public void onHdrChanged(boolean isHdrState) {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(37);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 37;
            msg.obj = Boolean.valueOf(isHdrState);
            this.mSreHandler.sendMessage(msg);
        }
    }

    public void onHdrChanged(IBinder displayToken, boolean isHdrState, int flags) {
        int displayId;
        if (!LcmFeature.mSupportBrUnifiedMapping || this.mSreHandler == null || (displayId = VivoDisplayEvent.getDisplayIdByToken(displayToken)) < 0) {
            return;
        }
        this.mSreHandler.removeMessages(37);
        Message msg = this.mSreHandler.obtainMessage();
        msg.what = 37;
        msg.arg1 = displayId;
        msg.arg2 = flags;
        msg.obj = Boolean.valueOf(isHdrState);
        this.mSreHandler.sendMessage(msg);
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onLowPowerChanged(int lowPowerLevel) {
        boolean bLowPower = this.mVivoLowPower.getLowPowerEnable();
        VSlog.d(TAG, "onLowPowerChanged lowPowerLevel=" + lowPowerLevel + " bLowPower=" + bLowPower);
        if (this.mSreHandler != null && this.mLowPower != bLowPower) {
            this.mSreHandler.removeMessages(33);
            Message msg = this.mSreHandler.obtainMessage();
            msg.what = 33;
            msg.obj = Boolean.valueOf(bLowPower);
            this.mSreHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String curPackage) {
        if (this.mLastPacakageName == null || (this.mLastPacakageName != null && !this.mLastPacakageName.equals(curPackage))) {
            VSlog.d(TAG, "Package changed to " + curPackage);
            Message message = this.mSreHandler.obtainMessage();
            message.obj = curPackage;
            message.what = 16;
            this.mSreHandler.sendMessage(message);
        }
        if (curPackage != null) {
            this.mLastPacakageName = curPackage;
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
    public void onSampleComponentChange(int displayId, long[] sampleComponent) {
        if (this.mSreHandler != null && sampleComponent != null && sampleComponent.length > 0) {
            Message message = this.mSreHandler.obtainMessage();
            message.arg1 = displayId;
            message.obj = sampleComponent;
            message.what = 8;
            this.mSreHandler.sendMessage(message);
        }
    }

    public void onPulseLevelChanged(int pulseLevel) {
        if (this.mSreHandler == null || this.mLastPulseLevel == pulseLevel) {
            return;
        }
        this.mLastPulseLevel = pulseLevel;
        int delay = 0;
        if (pulseLevel < 0 && !this.mTestState) {
            delay = 200;
        }
        Message message = this.mSreHandler.obtainMessage();
        message.arg1 = pulseLevel;
        message.what = 38;
        this.mSreHandler.sendMessageDelayed(message, delay);
    }

    private class SreHandler extends Handler {
        public SreHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NumberFormatException {
            if (VivoLcmSre.DEBUG && msg.what != 35) {
                VSlog.d(VivoLcmSre.TAG, "handleMessage " + VivoLcmSre.msgToString(msg.what));
            }
            switch (msg.what) {
                case 1:
                    VivoLcmSre.this.handleInitSreDisplay();
                    break;
                case 2:
                    VivoLcmSre.this.handleLuxChange(msg);
                    break;
                case 3:
                    VivoLcmSre.this.handleBrightnessCallbackChange(msg);
                    break;
                case 4:
                    VivoLcmSre.this.handleBlNodeDimming(msg);
                    break;
                case 5:
                    VivoLcmSre.this.handleAlarmChange(msg);
                    break;
                case 6:
                    VivoLcmSre.this.handleBetteryChange(msg);
                    break;
                case 7:
                    VivoLcmSre.this.handleBetteryTemperatureChange(msg);
                    break;
                case 8:
                    VivoLcmSre.this.handleSampleComponetChange(msg);
                    break;
                case 9:
                    VivoLcmSre.this.handleHbmLimitChange();
                    break;
                case 11:
                    VivoLcmSre.this.handleSreLimitChange();
                    break;
                case 13:
                    VivoLcmSre.this.handleAlarmTimeLimitChange();
                    break;
                case 16:
                    VivoLcmSre.this.handleForePackageChange(msg);
                    break;
                case 17:
                    int hbm_level = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_HBM_LEVEL, 0, 0);
                    VivoLcmSre.this.mVivoLcmSreDisplay[0].hbmChanged(hbm_level);
                    break;
                case 18:
                    int hbm_level_1 = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_HBM_BACK_LEVEL, 0, 0);
                    if (VivoLcmSre.this.mDoubleScreen) {
                        VivoLcmSre.this.mVivoLcmSreDisplay[1].hbmChanged(hbm_level_1);
                        break;
                    }
                    break;
                case 19:
                    int sre_level = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_SRE_LEVEL, 0, 0);
                    VivoLcmSre.this.mVivoLcmSreDisplay[0].sreChanged(sre_level);
                    break;
                case 20:
                    int sre_level_1 = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_SRE_BACK_LEVEL, 0, 0);
                    if (VivoLcmSre.this.mDoubleScreen) {
                        VivoLcmSre.this.mVivoLcmSreDisplay[1].sreChanged(sre_level_1);
                        break;
                    }
                    break;
                case 21:
                    int need_max_hbm = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_SET_MAX_HBM_BRIGHTNESS, 0, 0);
                    VivoLcmSre.this.mVivoLcmSreDisplay[0].setMaxHbm(need_max_hbm);
                    break;
                case 22:
                    int need_max_hbm_1 = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_SET_BACK_MAX_HBM_BRIGHTNESS, 0, 0);
                    if (VivoLcmSre.this.mDoubleScreen) {
                        VivoLcmSre.this.mVivoLcmSreDisplay[1].setMaxHbm(need_max_hbm_1);
                        break;
                    }
                    break;
                case 25:
                    int ltm = Settings.System.getIntForUser(VivoLcmSre.this.mContext.getContentResolver(), VivoLcmSre.VIVO_LTM_TEST, 0, 0);
                    if (VivoLcmSre.this.mVivoLtmController != null) {
                        VivoLcmSre.this.mVivoLtmController.setLuxOnTest(ltm == 1);
                        break;
                    }
                    break;
                case 31:
                    VivoLcmSre.this.handleBoardTemperatureChange(msg);
                    break;
                case 32:
                    VivoLcmSre.this.handleShellTemperatureChange(msg);
                    break;
                case 33:
                    VivoLcmSre.this.handleLowPowerChange(msg);
                    break;
                case 34:
                    VivoLcmSre.this.handleBrightnessStatusChange(msg);
                    break;
                case 35:
                    VivoLcmSre.this.handleFinalBrightnessChange(msg);
                    break;
                case 36:
                    VivoLcmSre.this.handleDisplayStateChange(msg);
                    break;
                case 37:
                    VivoLcmSre.this.handleHdrStateChange(msg);
                    break;
                case 38:
                    VivoLcmSre.this.handlePulseChange(msg);
                    break;
            }
        }
    }

    private void clearSreMsg() {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(2);
            this.mSreHandler.removeMessages(11);
            this.mSreHandler.removeMessages(9);
            if (this.mTimerSupport[0]) {
                this.mSreHandler.removeMessages(5);
                this.mSreHandler.removeMessages(13);
            }
        }
    }

    private void getSreConfig() {
        try {
            this.mLcmSreConfig = VivoLcmUtils.getLcmConfigObject(LcmContext.LCM_SRE_CONFIG_PATH, false);
            if (this.mLcmSreConfig == null) {
                VSlog.e(TAG, "getLcmSreConfig found empty object");
                return;
            }
            if (this.mLcmSreConfig.has("upLuxDelay")) {
                this.mUpLuxDelay = this.mLcmSreConfig.getInt("upLuxDelay");
            }
            if (this.mLcmSreConfig.has("downLuxDelay")) {
                this.mDownLuxDelay = this.mLcmSreConfig.getInt("downLuxDelay");
            }
            VSlog.d(TAG, "mUpLuxDelay=" + this.mUpLuxDelay + " mDownLuxDelay=" + this.mDownLuxDelay);
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse sre config file, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInitSreDisplay() throws NumberFormatException {
        getSreConfig();
        if (LcmContext.mIsFoldable || LcmContext.mIsFlip) {
            this.mDoubleScreen = true;
            this.mVivoLcmSreDisplay = new VivoLcmSreDisplay[2];
        } else {
            this.mVivoLcmSreDisplay = new VivoLcmSreDisplay[1];
        }
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            if (mPanelType.startsWith("amoled")) {
                this.mVivoLcmSreDisplay[i] = new VivoOledSreDisplay(i, this.mContext, this);
            } else if (mPanelType.startsWith("tft")) {
                this.mVivoLcmSreDisplay[i] = new VivoLcdSreDisplay(i, this.mContext, this);
            } else {
                this.mVivoLcmSreDisplay[i] = new VivoLcmSreDisplay(i, this.mContext, this);
            }
            int sreDisplayState = this.mVivoLcmSreDisplay[i].init(this.mLcmSreConfig, this.mAlarm, this.mFilter);
            if (sreDisplayState < 0) {
                VSlog.e(TAG, "display:" + i + " Fail to init sre");
            } else {
                enableLightSensor(false);
            }
        }
        Sensor sAmbientSensor = this.mLcmSensorManager.getAmbientSensor();
        if (sAmbientSensor == null) {
            VSlog.e(TAG, "AmbientSensor not support");
        } else {
            float fAmbientMaxLightLux = sAmbientSensor.getMaximumRange();
            VSlog.d(TAG, "AmbientSensor support maxLightLux=" + fAmbientMaxLightLux);
            this.mMaxSensorLightLux = (int) fAmbientMaxLightLux;
        }
        int maxLightLuxLevel = 10000;
        for (int i2 = 0; i2 < this.mVivoLcmSreDisplay.length; i2++) {
            this.mVivoLcmSreDisplay[i2].updateLuxTable(this.mMaxSensorLightLux);
            maxLightLuxLevel = this.mVivoLcmSreDisplay[i2].getMaxLightLuxLevel() < maxLightLuxLevel ? this.mVivoLcmSreDisplay[i2].getMaxLightLuxLevel() : maxLightLuxLevel;
            if (this.mVivoLcmSreDisplay[i2].needGraySample()) {
                if (this.mGrayLux < 0) {
                    this.mGrayLux = this.mVivoLcmSreDisplay[i2].getMaxLightLuxLevel();
                } else {
                    this.mGrayLux = this.mGrayLux < this.mVivoLcmSreDisplay[i2].getMaxLightLuxLevel() ? this.mGrayLux : this.mVivoLcmSreDisplay[i2].getMaxLightLuxLevel();
                }
            }
        }
        if (maxLightLuxLevel < 10000) {
            this.mLtmStartLux = maxLightLuxLevel;
        }
        if (this.mVivoLtmController != null) {
            this.mVivoLtmController.setLtmStartLux(this.mLtmStartLux);
        }
        VSlog.d(TAG, "Init mLtmStartLux to " + this.mLtmStartLux + " maxLightLuxLevel=" + maxLightLuxLevel);
        VivoDisplayState.registerDisplayStateListener(this, true);
        VivoTemperature.registerTempListener(this);
        VivoLowPower.registerLowPowerListener(this);
        this.mAppObserver.registerListener(this);
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            VivoBrightness.registerBrightnessListener(this, true);
        } else {
            VivoBrightness.registerBrightnessListener(this);
        }
        this.mContext.registerReceiver(this.mSreAlarmRecevier, this.mFilter, 2);
        registSreObservers();
        initPulseStatus();
        this.mVivoLowPower.registBatteryRecevier();
        if (LcmFeature.mHbmPolicyCpuFreqLimit) {
            initCpuInfo();
            for (int i3 = 0; i3 < this.mVivoLcmSreDisplay.length; i3++) {
                this.mVivoLcmSreDisplay[i3].parseCpuInfo(this.mCpuList, this.mCpuMaxFreq);
            }
        }
        this.mInitResult = 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleLuxChange(Message msg) {
        int lux = ((Integer) msg.obj).intValue();
        if (this.mVivoLtmController != null) {
            VSlog.d(TAG, "LTM:onSensorChanged sensor_type=AMBLIENT_TYPE lux=" + lux);
            this.mVivoLtmController.setLux(lux);
        }
        if (this.mInitResult != 0 || this.mHighTemp) {
            return;
        }
        checkAndUpdateGrayRegister(lux);
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].lcmLuxChanged(lux);
        }
        if (mVivoEventManager != null) {
            mVivoEventManager.noteEvent("POWER_ID_AMBIENT_LIGHT", "lux=" + lux);
        }
    }

    private void checkAndUpdateGrayRegister(int lux) {
        if (this.mVivoWindowGrayState == null || this.mGrayLux < 0) {
            return;
        }
        if (lux >= this.mGrayLux) {
            this.mVivoWindowGrayState.registerWindowGrayStateListener(this);
        } else {
            this.mVivoWindowGrayState.unregisterWindowGrayStateListener(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBlNodeDimming(Message msg) {
        int display = msg.arg1;
        int displayBlNodeLevel = msg.arg2;
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].blNodeLevelDimming(displayBlNodeLevel);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBrightnessCallbackChange(Message msg) {
        int displayId = msg.arg1;
        int flag = msg.arg2;
        if (flag == 0) {
            BrightnessCallbackInfo brightnessCallbackInfo = (BrightnessCallbackInfo) msg.obj;
            if (this.mVivoLcmSreDisplay != null && displayId < this.mVivoLcmSreDisplay.length && this.mVivoLcmSreDisplay[displayId] != null) {
                this.mVivoLcmSreDisplay[displayId].setLcmBrightnessCallback(brightnessCallbackInfo.displayToken, brightnessCallbackInfo.lcmBrightnessCallback);
                return;
            }
            return;
        }
        if (flag == 1 && this.mVivoLcmSreDisplay != null && displayId < this.mVivoLcmSreDisplay.length && this.mVivoLcmSreDisplay[displayId] != null) {
            this.mVivoLcmSreDisplay[displayId].clearLcmBrightnessCallback();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBrightnessStatusChange(Message msg) {
        int display = msg.arg1;
        int i = msg.arg2;
        if (this.mVivoLcmSreDisplay[display] != null && !this.mHighTemp) {
            this.mVivoLcmSreDisplay[display].updateSreStatus(this.mLastLux);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFinalBrightnessChange(Message msg) {
        int display = msg.arg1;
        int brightness = msg.arg2;
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].updateDisplayFinalBrightness(brightness);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDisplayStateChange(Message msg) {
        int displayId = msg.arg1;
        int i = msg.arg2;
        if (this.mDoubleScreen && LcmFeature.mHbmPolicyDsdLimit) {
            VivoLcmSreDisplay.mDsdHbmLimit = this.mVivoLcmSreDisplay[0].mPowerOn && this.mVivoLcmSreDisplay[1].mPowerOn;
            for (int i2 = 0; i2 < this.mVivoLcmSreDisplay.length; i2++) {
                this.mVivoLcmSreDisplay[i2].updateSreStatus(this.mLastLux);
            }
        } else if (this.mVivoLcmSreDisplay[displayId] != null && !this.mHighTemp) {
            this.mVivoLcmSreDisplay[displayId].updateSreStatus(this.mLastLux);
        }
        if (this.mDoubleScreen) {
            if (LcmFeature.mHbmPolicyDsdLimit) {
                if (this.mVivoLcmSreDisplay[0].mPowerOn == this.mVivoLcmSreDisplay[1].mPowerOn) {
                    disableLightSensor();
                    return;
                } else {
                    enableLightSensor(true);
                    return;
                }
            }
            if (this.mVivoLcmSreDisplay[0].mPowerOn || this.mVivoLcmSreDisplay[1].mPowerOn) {
                enableLightSensor(true);
                return;
            } else {
                disableLightSensor();
                return;
            }
        }
        if (this.mVivoLcmSreDisplay[0].mPowerOn) {
            enableLightSensor(true);
        } else {
            disableLightSensor();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHdrStateChange(Message msg) {
        boolean isHdrState = ((Boolean) msg.obj).booleanValue();
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
                this.mVivoLcmSreDisplay[i].hdrChanged(isHdrState);
            }
            return;
        }
        int displayId = msg.arg1;
        int flags = msg.arg2;
        if (this.mVivoLcmSreDisplay != null && displayId < this.mVivoLcmSreDisplay.length && this.mVivoLcmSreDisplay[displayId] != null) {
            if ((flags & 3) != 0) {
                this.mVivoLcmSreDisplay[displayId].hdrChanged(true);
            } else {
                this.mVivoLcmSreDisplay[displayId].hdrChanged(false);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAlarmChange(Message msg) {
        int index = msg.arg1;
        if (index < 0 || index > 1) {
            VSlog.e(TAG, "invalid index=" + index);
        } else {
            this.mVivoLcmSreDisplay[index].lcmAlarmChanged();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBetteryChange(Message msg) {
        int batteryLevel = msg.arg1;
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].batteryChanged(batteryLevel);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBetteryTemperatureChange(Message msg) {
        int batteryTemperature = msg.arg1;
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].batteryTemperatureChanged(batteryTemperature);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHbmLimitChange() {
        int hbmLimitLevel = getMaxHbmLimit();
        VSlog.d(TAG, "handleHbmLimitChange hbmLimitLevel = " + hbmLimitLevel);
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].hbmLimitChanged(hbmLimitLevel);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSreLimitChange() {
        VSlog.d(TAG, "handleSreLevelLimitChange");
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].sreLimitChanged(this.mLastLux);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAlarmTimeLimitChange() {
        VSlog.d(TAG, "handleAlarmTimeLimitChange");
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].alarmTimeLimitChanged();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBoardTemperatureChange(Message msg) {
        int boardTemperature = ((Integer) msg.obj).intValue();
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].boardTemperatureChanged(boardTemperature);
        }
        int i2 = msg.what;
        this.mHighTemp = checkIsHighTemperature(boardTemperature, i2);
        if (this.mInitResult == 0) {
            updateAllSreStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleShellTemperatureChange(Message msg) {
        int shellTemperature = ((Integer) msg.obj).intValue();
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].shellTemperatureChanged(shellTemperature);
        }
        int i2 = msg.what;
        this.mHighTemp = checkIsHighTemperature(shellTemperature, i2);
        if (this.mInitResult == 0) {
            updateAllSreStatus();
        }
    }

    private boolean checkIsHighTemperature(int temperature, int what) {
        int maxTemp = what == 32 ? 42 : 43;
        if (temperature >= maxTemp) {
            VSlog.d(TAG, "checkIsHighTemperature: temperature is too high, HBM is disable");
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleLowPowerChange(Message msg) {
        this.mLowPower = ((Boolean) msg.obj).booleanValue();
        if (this.mInitResult == 0) {
            updateAllSreStatus();
        }
    }

    private void updateAllSreStatus() {
        if (!this.mLowPower && !this.mHighTemp) {
            checkAndUpdateGrayRegister(this.mLastLux);
            for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
                this.mVivoLcmSreDisplay[i].enableSre(this.mLastLux);
            }
            return;
        }
        for (int i2 = 0; i2 < this.mVivoLcmSreDisplay.length; i2++) {
            this.mVivoLcmSreDisplay[i2].disableSre();
        }
    }

    private void enableLightSensor(boolean needLastLightEvent) {
        clearSreMsg();
        if (!this.mTestState) {
            this.mLcmSensorManager.registerLightSensorListener(this, needLastLightEvent);
        }
    }

    private void disableLightSensor() {
        this.mLcmSensorManager.unregisterLightSensorListener(this);
        if (this.mVivoWindowGrayState != null) {
            this.mVivoWindowGrayState.unregisterWindowGrayStateListener(this);
        }
        clearSreMsg();
        synchronized (this.mLuxLock) {
            this.mLastLux = 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleForePackageChange(Message msg) {
        String curPackage = (String) msg.obj;
        VSlog.d(TAG, "handleForePackageChange package=" + curPackage);
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].packageChanged(curPackage);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSampleComponetChange(Message msg) {
        int displayId = msg.arg1;
        long[] sampleComponent = (long[]) msg.obj;
        VSlog.d(TAG, "handleSampleComponetChange displayId=" + displayId);
        if (displayId < 0 || displayId >= this.mVivoLcmSreDisplay.length) {
            return;
        }
        this.mVivoLcmSreDisplay[displayId].sampleComponentChange(sampleComponent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePulseChange(Message msg) {
        int pulseLevel = msg.arg1;
        VSlog.d(TAG, "handlePulseChange pulseLevel=" + pulseLevel);
        for (int i = 0; i < this.mVivoLcmSreDisplay.length; i++) {
            this.mVivoLcmSreDisplay[i].pulseLevelChanged(pulseLevel);
        }
    }

    private class SreAlarmRecevier extends BroadcastReceiver {
        private SreAlarmRecevier() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            int index;
            String action = intent.getAction();
            if (action.equals(LcmContext.SRE_TIMEOUT_FRONT_ACTION)) {
                index = 0;
            } else if (action.equals(LcmContext.SRE_TIMEOUT_BACK_ACTION)) {
                index = 1;
            } else {
                VSlog.e(VivoLcmSre.TAG, "invalid action");
                return;
            }
            if (VivoLcmSre.DEBUG) {
                VSlog.d(VivoLcmSre.TAG, "display:" + index + " recevie timeout message");
            }
            VivoLcmSre.this.sendAlarmMsg(index);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendAlarmMsg(int index) {
        VSlog.d(TAG, "display:" + index + " sendAlarmMsg");
        this.mSreHandler.removeMessages(5);
        Message message = this.mSreHandler.obtainMessage();
        message.arg1 = index;
        message.what = 5;
        this.mSreHandler.sendMessage(message);
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryLevelChanged(int batteryLevel) {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(6);
            Message message = this.mSreHandler.obtainMessage();
            message.arg1 = batteryLevel;
            message.what = 6;
            this.mSreHandler.sendMessage(message);
        }
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryTemperatureChanged(int batteryTemperature) {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(7);
            Message message = this.mSreHandler.obtainMessage();
            message.arg1 = batteryTemperature;
            message.what = 7;
            this.mSreHandler.sendMessage(message);
        }
    }

    private void registSreObservers() {
        VSlog.d(TAG, "registSreObservers");
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.brightness.sre.VivoLcmSre.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:44:0x00ae  */
            @Override // android.database.ContentObserver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onChange(boolean r7, android.net.Uri r8) {
                /*
                    Method dump skipped, instructions count: 346
                    To view this dump change 'Code comments level' option to 'DEBUG'
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.sre.VivoLcmSre.AnonymousClass1.onChange(boolean, android.net.Uri):void");
            }
        };
        if (this.mContentObserver != null) {
            if (this.mVivoLcmSreDisplay[0].mHbmEnable) {
                Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_HBM_LEVEL, 0, 0);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_HBM_LEVEL), false, this.mContentObserver, -1);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_SET_MAX_HBM_BRIGHTNESS), false, this.mContentObserver, -1);
            }
            if (this.mVivoLcmSreDisplay[0].mSreEnable) {
                Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_SRE_LIMIT, 0, 0);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_SRE_LIMIT), false, this.mContentObserver, -1);
                Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_SRE_LEVEL, 0, 0);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_SRE_LEVEL), false, this.mContentObserver, -1);
            }
            if (this.mDoubleScreen) {
                if (this.mVivoLcmSreDisplay[1].mHbmEnable) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_HBM_BACK_LEVEL, 0, 0);
                    cr.registerContentObserver(Settings.System.getUriFor(VIVO_HBM_BACK_LEVEL), false, this.mContentObserver, -1);
                    cr.registerContentObserver(Settings.System.getUriFor(VIVO_SET_BACK_MAX_HBM_BRIGHTNESS), false, this.mContentObserver, -1);
                }
                if (this.mVivoLcmSreDisplay[1].mSreEnable) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_SRE_BACK_LEVEL, 0, 0);
                    cr.registerContentObserver(Settings.System.getUriFor(VIVO_SRE_BACK_LEVEL), false, this.mContentObserver, -1);
                }
            }
            if (this.mTimerSupport[0]) {
                Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_ALARM_TIME_LIMIT, 10, 0);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_ALARM_TIME_LIMIT), false, this.mContentObserver, -1);
            }
            if (!this.mVivoLcmSreDisplay[0].mSreEnable) {
                Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_MAX_HBM_LIMIT, -1, 0);
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_MAX_HBM_LIMIT), false, this.mContentObserver, -1);
            }
            if (LcmFeature.mSupportDcPulseSettingV2) {
                cr.registerContentObserver(Settings.Secure.getUriFor("vivo_dc_18_pulse_state"), false, this.mContentObserver, -1);
            }
        }
    }

    private void unregistSreObservers() {
        VSlog.d(TAG, "unregistSreObservers");
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
    }

    private boolean isMaxHbmLimitActivated() {
        return -1 != Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_MAX_HBM_LIMIT, -1, 0);
    }

    private int getMaxHbmLimit() {
        int iMaxHbmLimit = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_MAX_HBM_LIMIT, -1, 0);
        return iMaxHbmLimit;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onHbmLimitChanged() {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(9);
            this.mSreHandler.sendEmptyMessage(9);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onHbmLevelChanged(int main) {
        Message msg = this.mSreHandler.obtainMessage();
        if (main == 0) {
            msg.what = 17;
        } else {
            msg.what = 18;
        }
        this.mSreHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSetMaxHbmBrightness(int main) {
        Message msg = this.mSreHandler.obtainMessage();
        if (main == 0) {
            msg.what = 21;
        } else {
            msg.what = 22;
        }
        this.mSreHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSreLevelChanged(int main) {
        Message msg = this.mSreHandler.obtainMessage();
        if (main == 0) {
            msg.what = 19;
        } else {
            msg.what = 20;
        }
        this.mSreHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLtmTest() {
        Message msg = this.mSreHandler.obtainMessage();
        msg.what = 25;
        this.mSreHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSreLimitChanged() {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(11);
            this.mSreHandler.sendEmptyMessage(11);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAlarmTimeLimitChanged() {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(13);
            this.mSreHandler.sendEmptyMessage(13);
        }
    }

    public int getHbmBrightnessBound(int display) {
        return this.mVivoLcmSreDisplay[display].getTransitionPoint();
    }

    public void readyToHbmBrightness(int display) {
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].readyToHbmBrightness();
        }
    }

    public void updateBlLevelToLcm(int display, int displayBacklightLevel) {
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].updateBlLevelToLcm(displayBacklightLevel);
        }
    }

    public void readyToNormalBrightness(int display) {
        removeApDimingMsg();
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].readyToNormalBrightness();
        }
    }

    public void notifyHdrRemapToHbmForLcd(int display, int level) {
        if (this.mVivoLcmSreDisplay[display] != null) {
            this.mVivoLcmSreDisplay[display].notifyHdrRemapToHbm(level);
        }
    }

    protected void onBlLevelDimming(int bDisplayBacklightLevel, int displayId) {
        VSlog.d(TAG, "display:" + displayId + " bl_level diming event, target level " + bDisplayBacklightLevel);
        if (this.mSreHandler != null) {
            removeApDimingMsg();
            Message message = this.mSreHandler.obtainMessage();
            message.arg1 = displayId;
            message.arg2 = bDisplayBacklightLevel;
            message.what = 4;
            this.mSreHandler.sendMessage(message);
        }
    }

    protected void removeApDimingMsg() {
        if (this.mSreHandler != null) {
            this.mSreHandler.removeMessages(4);
        }
    }

    public int getHbmLevel(int displayId) {
        if (this.mVivoLcmSreDisplay != null && displayId < this.mVivoLcmSreDisplay.length && this.mVivoLcmSreDisplay[displayId] != null) {
            return this.mVivoLcmSreDisplay[displayId].getHbmLevel();
        }
        return 0;
    }

    public void setTestState(boolean isTestState) {
        this.mTestState = isTestState;
    }

    public boolean getLcmSreEnable(int displayId) {
        if (this.mVivoLcmSreDisplay[displayId] != null) {
            return this.mVivoLcmSreDisplay[displayId].mLcmSreEnable;
        }
        return false;
    }

    public void unregistSreListenner() {
        VivoBrightness.unregisterBrightnessListener(this);
        VivoTemperature.unregisterTempListener(this);
        disableLightSensor();
    }

    public void registSreListenner() {
        VivoBrightness.registerBrightnessListener(this);
        VivoTemperature.registerTempListener(this);
        enableLightSensor(true);
    }
}
