package com.android.server.display.common.utils;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import com.android.server.FgThread;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.callback.ITempCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import java.io.File;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoTemperature implements IPowerStateCallback {
    public static final int INVALID_TEMP_VALUE = -300;
    public static final int MAX_SHELL_TEMPERATURE = 85;
    public static final int MIN_SHELL_TEMPERATURE = -35;
    public static final int MSG_SCHEDULE_HIGH_TEMP_CHECK = 0;
    static final String TAG = "VivoTemperature";
    private Context mContext;
    private static final ArrayList<ITempCallback> mTempListeners = new ArrayList<>();
    private static volatile VivoTemperature mVivoTemp = null;
    private static boolean mHightTempTest = LcmProperty.getBoolean(LcmProperty.HIGHT_TEMP_TEST);
    public static int TEMPERATURE_MAX = 47;
    private static int CHECK_TEMPERATURE_TIME = 30000;
    public static int SCREEN_OFF = 0;
    public static int SCREEN_ON = 1;
    private static int mIntervalsWritePanleTempTime = 300000;
    private static String mPanelTempPath = null;
    private final Object mPowerLock = new Object();
    private int mScreenState = -1;
    private final Object mTempLock = new Object();
    boolean mIsHighTemp = false;
    private boolean mShellTempSupport = false;
    private Runnable mCheckTempRunnable = new Runnable() { // from class: com.android.server.display.common.utils.VivoTemperature.1
        @Override // java.lang.Runnable
        public void run() {
            boolean needCheckTempAgain = false;
            int temperature = VivoTemperature.this.getCurrentTemperature();
            int shellTemp = VivoTemperature.this.mShellTempSupport ? FtDeviceInfo.getShellTempure() : VivoTemperature.INVALID_TEMP_VALUE;
            synchronized (VivoTemperature.mTempListeners) {
                for (int i = VivoTemperature.mTempListeners.size() - 1; i >= 0; i--) {
                    ITempCallback listener = (ITempCallback) VivoTemperature.mTempListeners.get(i);
                    listener.onBoardTemperatureChanged(temperature);
                    if (VivoTemperature.this.checkShellTemperature(shellTemp)) {
                        listener.onShellTemperatureChanged(shellTemp);
                    }
                    needCheckTempAgain |= listener.needCheckTemperature();
                }
            }
            if (needCheckTempAgain) {
                VivoTemperature.this.mHandler.postDelayed(VivoTemperature.this.mCheckTempRunnable, VivoTemperature.CHECK_TEMPERATURE_TIME);
            }
        }
    };
    private Runnable mWritePanleTempRunnable = new Runnable() { // from class: com.android.server.display.common.utils.VivoTemperature.2
        @Override // java.lang.Runnable
        public void run() {
            int panleTemp = VivoTemperature.this.getPanleTempure();
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL_INFO_PATH, "thermal_compensate=" + Integer.toString(panleTemp));
            VivoTemperature.this.mHandler.postDelayed(VivoTemperature.this.mWritePanleTempRunnable, VivoTemperature.mIntervalsWritePanleTempTime);
        }
    };
    private Handler mHandler = new TemperatureHandler(FgThread.get().getLooper());

    private VivoTemperature(Context context) throws NumberFormatException {
        this.mContext = context;
        this.mHandler.sendEmptyMessage(0);
        getShellTempSupport();
        VivoPowerState.registerPowerListener(this);
        onPowerOn();
    }

    public static VivoTemperature getInstance(Context context) {
        VivoTemperature vivoTemperature;
        synchronized (VivoTemperature.class) {
            if (mVivoTemp == null) {
                mVivoTemp = new VivoTemperature(context);
            }
            vivoTemperature = mVivoTemp;
        }
        return vivoTemperature;
    }

    private void getShellTempSupport() throws NumberFormatException {
        String shellTempSupportStr = VivoLcmUtils.readKernelNode(LcmContext.SHELL_TEMP_SUPPORT_PATH);
        if (shellTempSupportStr != null && shellTempSupportStr.matches("\\d+")) {
            int shellTempSupport = Integer.parseInt(shellTempSupportStr);
            this.mShellTempSupport = shellTempSupport == 1;
        }
        if (!this.mShellTempSupport) {
            VSlog.d(TAG, "getShellTempSupport: the shell temperature is unsupported");
        }
    }

    public boolean isShellTempSupport() {
        return this.mShellTempSupport;
    }

    private final class TemperatureHandler extends Handler {
        public TemperatureHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    VivoTemperature.this.scheduleHighTempCheck();
                    break;
            }
        }
    }

    public void scheduleHighTempCheck() {
        if (getSceeenState() == SCREEN_ON) {
            if (this.mHandler.hasCallbacks(this.mCheckTempRunnable)) {
                this.mHandler.removeCallbacks(this.mCheckTempRunnable);
            }
            this.mHandler.post(this.mCheckTempRunnable);
        } else if (getSceeenState() == SCREEN_OFF && this.mHandler.hasCallbacks(this.mCheckTempRunnable)) {
            this.mHandler.removeCallbacks(this.mCheckTempRunnable);
        }
    }

    public void schedulePanleTempCheck() {
        if (getSceeenState() == SCREEN_ON) {
            if (this.mHandler.hasCallbacks(this.mWritePanleTempRunnable)) {
                this.mHandler.removeCallbacks(this.mWritePanleTempRunnable);
            }
            this.mHandler.post(this.mWritePanleTempRunnable);
        } else if (getSceeenState() == SCREEN_OFF && this.mHandler.hasCallbacks(this.mWritePanleTempRunnable)) {
            this.mHandler.removeCallbacks(this.mWritePanleTempRunnable);
        }
    }

    public static void registerTempListener(ITempCallback listener) {
        synchronized (mTempListeners) {
            if (!mTempListeners.contains(listener)) {
                mTempListeners.add(listener);
                VSlog.d(TAG, "registerTempListener:  " + listener);
            }
        }
    }

    public static void unregisterTempListener(ITempCallback listener) {
        synchronized (mTempListeners) {
            if (mTempListeners.contains(listener)) {
                mTempListeners.remove(listener);
                VSlog.d(TAG, "unregisterTempListener:  " + listener);
            }
        }
    }

    public int getCurrentTemperature() {
        if (!mHightTempTest) {
            int temperature = FtDeviceInfo.getBoardTempure();
            return temperature;
        }
        int temperature2 = Settings.Global.getInt(this.mContext.getContentResolver(), "setting_for_tempure_limit", 28);
        return temperature2;
    }

    public boolean checkIsHighTemperature(int temperature) {
        if (temperature >= TEMPERATURE_MAX) {
            VSlog.d(TAG, "checkIsHighTemperature: temperature is to high");
            return true;
        }
        return false;
    }

    public boolean checkIsHighTemperature() {
        int temperature = getCurrentTemperature();
        if (temperature >= TEMPERATURE_MAX) {
            VSlog.d(TAG, "checkIsHighTemperature: temperature is to high");
            return true;
        }
        return false;
    }

    public boolean checkShellTemperature(int temperature) {
        if (temperature == -300) {
            return false;
        }
        if (temperature < -35 || temperature > 85) {
            VSlog.e(TAG, "checkShellTemperature: the shell temperature[" + temperature + "] is invalid");
            return false;
        }
        return true;
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
        VSlog.d(TAG, "onPowerOn");
        setSceeenState(SCREEN_ON);
        scheduleHighTempCheck();
        schedulePanleTempCheck();
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
        VSlog.d(TAG, "onPowerOff");
        setSceeenState(SCREEN_OFF);
        scheduleHighTempCheck();
        schedulePanleTempCheck();
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    private void setSceeenState(int state) {
        synchronized (this.mPowerLock) {
            this.mScreenState = state;
        }
    }

    private int getSceeenState() {
        int i;
        synchronized (this.mPowerLock) {
            i = this.mScreenState;
        }
        return i;
    }

    private void setHighTemp(boolean bHighTemp) {
        synchronized (this.mTempLock) {
            this.mIsHighTemp = bHighTemp;
        }
    }

    private boolean getHighTemp() {
        boolean z;
        synchronized (this.mTempLock) {
            z = this.mIsHighTemp;
        }
        return z;
    }

    private boolean initPanleTempPath() {
        File dir = new File("sys/class/thermal/");
        if (dir.exists() && dir.isDirectory()) {
            File[] dirs = dir.listFiles();
            if (dirs == null || dirs.length == 0) {
                VSlog.e(TAG, "initPanleTempPath dir permission error ");
                return false;
            }
            for (int i = 0; i < dirs.length; i++) {
                if (dirs[i].isDirectory()) {
                    String path = dirs[i].getAbsolutePath();
                    String OwnerType = VivoLcmUtils.readKernelNode(path + "/type");
                    if (OwnerType != null && OwnerType.matches("tz_shell_tmax")) {
                        mPanelTempPath = path + "/temp";
                        VSlog.d(TAG, "panel temp path is " + mPanelTempPath);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getPanleTempure() {
        if (mPanelTempPath == null) {
            VSlog.d(TAG, "panle_temp_path is null");
            if (!initPanleTempPath()) {
                VSlog.e(TAG, "initPanleTempPath failed ");
                return -1;
            }
        }
        String getline = VivoLcmUtils.readKernelNode(mPanelTempPath);
        if (getline == null) {
            return -1;
        }
        try {
            int realtemp = Integer.parseInt(getline) / 1000;
            return realtemp;
        } catch (Exception e) {
            VSlog.e(TAG, "get panle Tempure error : " + e.getMessage());
            return -1;
        }
    }
}
