package com.android.server.display.color;

import android.animation.TypeEvaluator;
import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.MathUtils;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.VivoDragStateImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.sensor.implement.SensorConfig;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivo.hardware.vivodispcolor.ISttDataCallback;
import vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDispColor {
    private static final int COLOR_CORRECTION_MASK = 2048;
    private static final int DISP_COLOR_DISPLAY_BUILTIN2 = 4;
    private static final int DISP_COLOR_DISPLAY_PRIMARY = 1;
    private static final int DISP_PANEL_ADJUST_UPDATE_INTERVAL = 60;
    public static final int DISP_STATE_NOCHANGE = 0;
    public static final int DISP_STATE_OFF = 1;
    private static final int DISP_STATE_ON = 3;
    public static final int DISP_STATE_RESTORE = 2;
    private static final String FILE_PATH_SHELL_TEMPURE = "sys/class/fuelsummary/tshell_shell";
    private static final String LOW_GRAYSCALE_VC_FILE_PATCH = "/vendor/etc/vivo_display/LowGrayscaleVisualCompensation.json";
    private static final int MSG_BATTERY_TEMPERATURE_CHANGE = 16;
    private static final int MSG_BRIGHTNESS_STATE_CHANGE = 5;
    private static final int MSG_CLEAR_DEBURN_IN_COUNT_DATA = 14;
    private static final int MSG_PARTIAL_UPDATE_STATE_CHANGE = 6;
    private static final int MSG_REDUCE_DBI_FREQUENCY = 17;
    private static final int MSG_SET_COLOR_TEMPERATURE = 11;
    private static final int MSG_STOP_DEBURN_IN = 13;
    private static final int MSG_UPDATE_COLOR_TEMPERATURE_TO_SENSOR = 12;
    private static final int MSG_UPDATE_PANEL_ADJUST_VALUE = 8;
    private static final int MSG_UPDATE_PU_AND_DE = 10;
    private static final int MSG_UPDATE_PU_LISTENER = 15;
    private static final int MSG_VIVO_COLOR_CORRECTION = 7;
    private static final int MSG_VIVO_COLOR_UPDATE_SHARPNESS = 9;
    private static final String PANEL_BOE_ILI7838E_CMD = "panel_boe_ili7838e_cmd";
    static final String TAG = "VivoDispColor";
    private ColorCoordinatesValueAnimator mAnimator;
    private DispColorBrightnessCallback mBrightnessCallback;
    private Context mContext;
    private DispColorHandler mDispColorHandler;
    private HandlerThread mDispColorThread;
    private Supplier<IVivoDispColorAdapter> mIVivoDispColorService;
    private int mLutBLhbmax;
    private int mLutHighBrightnessStep;
    private int mLutLuminanceStep;
    private String mPanelName;
    private IVivoDispColorAdapter mVinfDispColor;
    private static final float[] mCenterXY7200 = {0.19669f, 0.45862f};
    private static final float[] mCenterXY6500 = {0.19783f, 0.46832f};
    private static volatile VivoDispColor mVivoDispColor = null;
    private HashMap<Integer, Integer> mCurLutBLMap = new HashMap<>();
    private HashMap<Integer, Integer> mCurHDRLutBLMap = new HashMap<>();
    private int mCurBLDisplay = 1;
    private final Object mLutBLLock = new Object();
    private final Object mGrayscaleCompensationLock = new Object();
    private int mCurBrightness = -1;
    private int mDBVtempureCount = 0;
    private int mCurDBVlevel = -1;
    private int mCurTempureLevel = -1;
    private int mGrayscaleCompensationState = 0;
    private int mBrightnessMax = 0;
    private ArrayList<Integer> mDBVintervalList = new ArrayList<>();
    private ArrayList<Integer> mTempureIntervalList = new ArrayList<>();
    private final Object mColorTemperatureUpdateLock = new Object();
    private boolean mNeedUpdateColorTemperatureToSensor = true;
    private boolean mColorTempEnable = false;
    int mAnimationInterval = 0;
    private final double[] mColorCoordinates7250 = {0.303d, 0.314d};
    private final double[] mColorCoordinates6500 = {0.3127d, 0.329d};
    private double[] mCurCoordinates = {0.303d, 0.314d};
    private ColorCoordinatesEvaluator mEvaluator = new ColorCoordinatesEvaluator();
    private int mBatteryTemperature = 300;
    private int mTemperature_threshold = VivoDragStateImpl.VIEW_DURATION;
    private int mBatteryTemperatureLevel = 0;
    private int mSBDStrength = 0;
    private float[] mLinearMatrix3x3 = {1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
    private int mPuStateDisplay = 1;
    private ArrayList<PartialUpdateICstateListener> mPUICstatelistener = new ArrayList<>();

    public interface PartialUpdateICstateListener {
        void onPUICstateChange(int i);
    }

    public static VivoDispColor getInstance(Context context) {
        if (mVivoDispColor == null) {
            synchronized (VivoDispColor.class) {
                if (mVivoDispColor == null) {
                    mVivoDispColor = new VivoDispColor(context);
                }
            }
        }
        return mVivoDispColor;
    }

    private VivoDispColor(Context context) throws JSONException {
        this.mIVivoDispColorService = null;
        this.mVinfDispColor = null;
        this.mLutLuminanceStep = 20;
        this.mLutHighBrightnessStep = 200;
        this.mLutBLhbmax = 20;
        this.mDispColorThread = null;
        this.mDispColorHandler = null;
        this.mBrightnessCallback = null;
        this.mPanelName = "unknown";
        this.mContext = context;
        this.mIVivoDispColorService = new VintfHalCache();
        if (this.mIVivoDispColorService != null) {
            this.mVinfDispColor = this.mIVivoDispColorService.get();
        } else {
            VSlog.d(TAG, "mIVivoDispColorService == null");
        }
        this.mCurLutBLMap.put(1, Integer.valueOf(LcmFeature.mLutBLmax + 1));
        this.mCurLutBLMap.put(4, Integer.valueOf(LcmFeature.mLutBLmax + 1));
        this.mCurHDRLutBLMap.put(1, Integer.valueOf(LcmFeature.mLutBLmax + 1));
        this.mCurHDRLutBLMap.put(4, Integer.valueOf(LcmFeature.mLutBLmax + 1));
        this.mDispColorThread = new HandlerThread("vivo_disp_color");
        this.mDispColorThread.start();
        this.mDispColorHandler = new DispColorHandler(this.mDispColorThread.getLooper());
        if (LcmFeature.mSupport100NitsLut || LcmFeature.mDispGrayscaleCompensation) {
            this.mBrightnessCallback = new DispColorBrightnessCallback();
            if (this.mBrightnessCallback != null) {
                VivoBrightness.registerBrightnessListener(this.mBrightnessCallback);
            }
        }
        if (LcmFeature.mDispGrayscaleCompensation) {
            initDispGrayscaleCompensation();
        }
        if (LcmFeature.mSupport100NitsLut) {
            int iLcm2nit = (int) SensorConfig.lcm2nit(SensorConfig.maxLcmBrightness());
            if (LcmFeature.mLutLuminance != -1 && iLcm2nit > LcmFeature.mLutLuminance) {
                iLcm2nit = LcmFeature.mLutLuminance;
            }
            if (iLcm2nit >= LcmFeature.mLutBLmax) {
                this.mLutLuminanceStep = iLcm2nit / LcmFeature.mLutBLmax;
            }
            if (LcmFeature.mSupport100NitsLut) {
                this.mLutHighBrightnessStep = LcmFeature.mLutLuminanceNormalMax - LcmFeature.mLutLuminance;
                if (this.mLutHighBrightnessStep <= 0) {
                    this.mLutHighBrightnessStep = 200;
                }
                this.mLutBLhbmax = LcmFeature.mLutBLmax + ((LcmFeature.mLutLuminanceMax - LcmFeature.mLutLuminance) / this.mLutHighBrightnessStep);
            }
        }
        if (LcmFeature.mSupportTemperatureGary || LcmProperty.mDeburnInSupport) {
            registBatteryTemperatureReceiver();
        }
        this.mPanelName = VivoLcmUtils.getLcmPanelName();
    }

    public Handler getDispColorThreadHandler() {
        return this.mDispColorHandler;
    }

    public int setSBDEnable(boolean enable) {
        if (this.mVinfDispColor == null) {
            return 0;
        }
        try {
            int errorint = this.mVinfDispColor.setSBDEnable(enable);
            return errorint;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            return 0;
        }
    }

    public int setSBDEnableStepStrength(int enable, int step, int strength) throws RemoteException {
        int errorint = 0;
        if (this.mVinfDispColor != null) {
            try {
                errorint = this.mVinfDispColor.setSBDEnableStepStrength(enable, step, strength);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (errorint == 1 && enable != 0) {
            this.mSBDStrength = strength;
        } else {
            this.mSBDStrength = 0;
        }
        return errorint;
    }

    public int getSBDStrength() {
        return this.mSBDStrength;
    }

    public void setDispOddmr(int cmd) {
        if (this.mPanelName.contains(PANEL_BOE_ILI7838E_CMD)) {
            VSlog.d(TAG, "setDispOddmr cmd = " + cmd);
            if (this.mVinfDispColor != null) {
                try {
                    this.mVinfDispColor.setDispOddmr(cmd);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
        }
    }

    public void stopDbi() {
        Message msg = this.mDispColorHandler.obtainMessage(13);
        this.mDispColorHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopDeburnin() {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setDispOddmr(128);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public void setPanelStateFromSDA(int state) {
        if (state == 1) {
            Message msg = this.mDispColorHandler.obtainMessage(14);
            this.mDispColorHandler.sendMessage(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearDeburnInCountData() {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setDispOddmr(129);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public void reduceDbiFrequency(int freq) {
        Message msg = this.mDispColorHandler.obtainMessage(17);
        msg.arg1 = freq;
        this.mDispColorHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDbiFrequency(int freq) {
        if (LcmProperty.mDeburnInSupport && this.mVinfDispColor != null) {
            try {
                int[] input = {freq};
                this.mVinfDispColor.performDBI(2, input);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public float[] getSBDCcorrColorMatrix() {
        VSlog.d(TAG, "getSBDCcorrColorMatrix");
        float[] SBDCcorrColorMatrix = {1.0f, 1.0f, 1.0f};
        if (this.mVinfDispColor != null) {
            try {
                return this.mVinfDispColor.getSBDCcorrColorMatrix();
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return SBDCcorrColorMatrix;
            }
        }
        return SBDCcorrColorMatrix;
    }

    public int setMatrix2BlueLightRatioEnable(boolean enable) {
        if (this.mVinfDispColor == null) {
            return 0;
        }
        try {
            int errorint = this.mVinfDispColor.setMatrix2BlueLightRatioEnable(enable);
            return errorint;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            return 0;
        }
    }

    public void setMatrix2BlueLightRatio(float[] matrix, int nonLinear) {
        if (matrix.length != 6) {
            return;
        }
        StringBuilder param = new StringBuilder();
        param.append("[");
        for (int i = 0; i < 6; i++) {
            if (i < 5) {
                param.append(matrix[i]);
                param.append(", ");
            } else if (i == 5) {
                param.append(matrix[i]);
                param.append("]");
            }
        }
        VSlog.d(TAG, "setMatrix2BlueLightRatio nonLinear = " + nonLinear + ", matrix = " + ((Object) param));
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setMatrix2BlueLightRatio(matrix, nonLinear);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public float[] getBlueLightRatio() {
        VSlog.d(TAG, "getBlueLightRatio");
        float[] blueLightRatio = {1.0f, 1.0f};
        if (this.mVinfDispColor != null) {
            try {
                return this.mVinfDispColor.getBlueLightRatio();
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return blueLightRatio;
            }
        }
        return blueLightRatio;
    }

    public void setColorTransformLinear(float[] matrix, int step) {
        if (this.mVinfDispColor != null) {
            try {
                if (!Arrays.equals(this.mLinearMatrix3x3, matrix)) {
                    System.arraycopy(matrix, 0, this.mLinearMatrix3x3, 0, matrix.length);
                    this.mVinfDispColor.setColorTransformLinear(this.mLinearMatrix3x3, step);
                }
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public float[] getColorTransformLinear() {
        return this.mLinearMatrix3x3;
    }

    public void setPartialUpdateEnable(boolean enable, int display) {
        Message msg = this.mDispColorHandler.obtainMessage(6);
        if (enable) {
            msg.arg1 = 3;
        } else {
            msg.arg1 = 1;
        }
        if (display == 0) {
            this.mPuStateDisplay = 1;
        } else {
            this.mPuStateDisplay = 4;
        }
        msg.arg2 = this.mPuStateDisplay;
        this.mDispColorHandler.sendMessage(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setPartialUpdateEnable(int state, int display) {
        VSlog.d(TAG, "setPartialUpdateEnable state:" + state + "display:" + display);
        if (this.mVinfDispColor != null) {
            try {
                if (LcmFeature.mSupportAppPartialUpdateV2) {
                    this.mVinfDispColor.setPartialUpdateEnableAsync(state, display);
                } else {
                    this.mVinfDispColor.setSharpnessAndPartialUpdate(0, state);
                }
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSharpnessState(int state) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setSharpnessAndPartialUpdate(state, 0);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSharpnessAndPartialUpdateState(int sharpness, int partialUpdate) {
        VSlog.d(TAG, "setSharpnessAndPartialUpdate:" + sharpness + ", " + partialUpdate);
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setSharpnessAndPartialUpdate(sharpness, partialUpdate);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePUstateListener(int puState) {
        Iterator<PartialUpdateICstateListener> it = this.mPUICstatelistener.iterator();
        while (it.hasNext()) {
            PartialUpdateICstateListener listener = it.next();
            listener.onPUICstateChange(puState);
        }
    }

    public void updateDispStateForNovaIc(int sharpness, int partialUpdate) {
        Message msg = this.mDispColorHandler.obtainMessage(15);
        msg.arg1 = partialUpdate;
        this.mDispColorHandler.sendMessage(msg);
        if (partialUpdate == 1 && this.mVinfDispColor != null) {
            try {
                if (LcmFeature.mSupportAppPartialUpdateV2) {
                    this.mVinfDispColor.setPartialUpdateEnableSync(partialUpdate, this.mPuStateDisplay);
                } else {
                    this.mVinfDispColor.setSharpnessAndPartialUpdate(0, partialUpdate);
                }
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public void setLayerColor(String layer, boolean enable) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setLayerColor(layer, enable);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    class DispTemperatureBroadcastReceiver extends BroadcastReceiver {
        DispTemperatureBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                int batteryTemperature = intent.getIntExtra("temperature", 0);
                Message msg = VivoDispColor.this.mDispColorHandler.obtainMessage(16);
                msg.arg1 = batteryTemperature;
                VivoDispColor.this.mDispColorHandler.sendMessage(msg);
            }
        }
    }

    private void registBatteryTemperatureReceiver() {
        DispTemperatureBroadcastReceiver mDtBroadcastReceiver = new DispTemperatureBroadcastReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.BATTERY_CHANGED");
        this.mContext.registerReceiver(mDtBroadcastReceiver, intentFilter, 2);
    }

    public void onBatteryTemperatureChanged(int batteryTemperature) {
        int btlevel;
        if (LcmFeature.mSupportTemperatureGary) {
            if (!LcmFeature.mSupportTemperatureGaryV2) {
                if (this.mBatteryTemperature < batteryTemperature && batteryTemperature > this.mTemperature_threshold && this.mBatteryTemperature <= this.mTemperature_threshold) {
                    int ret = VivoLcmUtils.writeKernelNode("sys/lcm/panel_info", "thermal_compensate=1");
                    VSlog.d(TAG, "onReceivebatteryTemperature level 1; ret:" + ret);
                }
                int ret2 = this.mBatteryTemperature;
                if (ret2 > batteryTemperature && batteryTemperature < this.mTemperature_threshold - 1 && this.mBatteryTemperature >= this.mTemperature_threshold - 1) {
                    int ret3 = VivoLcmUtils.writeKernelNode("sys/lcm/panel_info", "thermal_compensate=0");
                    VSlog.d(TAG, "onReceivebatteryTemperature level 0; ret:" + ret3);
                }
                this.mBatteryTemperature = batteryTemperature;
            } else {
                if (batteryTemperature < 300) {
                    btlevel = 0;
                } else if (batteryTemperature < 350) {
                    btlevel = 1;
                } else if (batteryTemperature < 400) {
                    btlevel = 2;
                } else {
                    btlevel = 3;
                }
                if (btlevel != this.mBatteryTemperatureLevel) {
                    this.mBatteryTemperatureLevel = btlevel;
                    String thermal_compensate = "thermal_compensate=" + this.mBatteryTemperatureLevel;
                    int ret4 = VivoLcmUtils.writeKernelNode("sys/lcm1/panel_info", thermal_compensate);
                    VSlog.d(TAG, "onReceivebatteryTemperature level: " + this.mBatteryTemperatureLevel + "; ret:" + ret4);
                }
            }
        }
        if (LcmProperty.mDeburnInSupport) {
            VSlog.i(TAG, "onBatteryTemperatureChanged:" + batteryTemperature);
            if (this.mVinfDispColor != null) {
                try {
                    int[] input = {batteryTemperature / 10};
                    this.mVinfDispColor.performDBI(1, input);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
        }
    }

    public void onBrightnessChangedForDispColor(int brightness, boolean primaryDisplay) {
        if (LcmFeature.mSupport100NitsLut) {
            if (primaryDisplay) {
                onBrightnessChangedForLut(brightness, 1);
            } else {
                onBrightnessChangedForLut(brightness, 4);
            }
        }
        if (LcmFeature.mDispGrayscaleCompensation) {
            if (LcmFeature.mSurpportVivoSmoothBrightness) {
                onBrightnessChangedForDispPanel((int) (brightness / 4.67d));
            } else {
                onBrightnessChangedForDispPanel(brightness);
            }
        }
    }

    public void onBrightnessNitsChanged(int nits) {
        int lutBL = nits / this.mLutLuminanceStep;
        if (lutBL > LcmFeature.mLutBLmax) {
            lutBL = LcmFeature.mLutBLmax;
        }
        synchronized (this.mLutBLLock) {
            int curLutBL = this.mCurHDRLutBLMap.getOrDefault(Integer.valueOf(this.mCurBLDisplay), 0).intValue();
            if (lutBL != curLutBL) {
                VSlog.d(TAG, "onBrightnessNitsChanged lutBL:" + lutBL);
                Message msg = this.mDispColorHandler.obtainMessage(5);
                msg.arg1 = lutBL;
                msg.arg2 = this.mCurBLDisplay;
                this.mDispColorHandler.sendMessage(msg);
                this.mCurHDRLutBLMap.replace(Integer.valueOf(this.mCurBLDisplay), Integer.valueOf(lutBL));
            }
        }
    }

    public void onHBMChangedForDispColor(boolean hbmOn) {
        if (hbmOn) {
            this.mCurBrightness = this.mBrightnessMax + 1;
        }
    }

    private void onBrightnessChangedForDispPanel(int brightness) {
        if (this.mCurBrightness == 0 && brightness != 0) {
            this.mCurBrightness = brightness;
            synchronized (this.mGrayscaleCompensationLock) {
                if (this.mGrayscaleCompensationState == 0) {
                    Message msg = this.mDispColorHandler.obtainMessage(8);
                    this.mDispColorHandler.sendMessage(msg);
                    this.mGrayscaleCompensationState = 1;
                }
            }
            return;
        }
        this.mCurBrightness = brightness;
    }

    private void onBrightnessChangedForLut(int brightness, int display) {
        int nits;
        int lutBL;
        if (LcmFeature.mSupportBrUnifiedMapping) {
            nits = (int) SensorConfig.realLcm2Nit(brightness);
        } else {
            nits = (int) SensorConfig.lcm2nit(brightness);
        }
        int lutBL2 = nits / this.mLutLuminanceStep;
        if (LcmFeature.mSupportHighBrightnessLut) {
            if (nits < LcmFeature.mLutLuminance) {
                lutBL = lutBL2;
            } else {
                int lutBL3 = LcmFeature.mLutBLmax + ((nits - LcmFeature.mLutLuminance) / this.mLutHighBrightnessStep);
                if (lutBL3 <= this.mLutBLhbmax) {
                    lutBL = lutBL3;
                } else {
                    lutBL = this.mLutBLhbmax;
                }
            }
            synchronized (this.mLutBLLock) {
                this.mCurBLDisplay = display;
                int curLutBL = this.mCurLutBLMap.getOrDefault(Integer.valueOf(display), 0).intValue();
                if (curLutBL != lutBL) {
                    VSlog.d(TAG, "curLutBL:" + curLutBL + " lutBL:" + lutBL + " display:" + display);
                    Message msg = this.mDispColorHandler.obtainMessage(5);
                    msg.arg1 = lutBL;
                    msg.arg2 = display;
                    this.mDispColorHandler.sendMessage(msg);
                    this.mCurLutBLMap.replace(Integer.valueOf(display), Integer.valueOf(lutBL));
                }
            }
            return;
        }
        if (lutBL2 > LcmFeature.mLutBLmax) {
            lutBL2 = LcmFeature.mLutBLmax;
        }
        synchronized (this.mLutBLLock) {
            this.mCurBLDisplay = display;
            int curLutBL2 = this.mCurLutBLMap.getOrDefault(Integer.valueOf(display), 0).intValue();
            int curHDRLutBL = this.mCurHDRLutBLMap.getOrDefault(Integer.valueOf(display), 0).intValue();
            if (curLutBL2 != lutBL2) {
                VSlog.d(TAG, "curLutBL:" + curLutBL2 + " lutBL:" + lutBL2 + " display:" + display);
                if (curHDRLutBL == curLutBL2) {
                    Message msg2 = this.mDispColorHandler.obtainMessage(5);
                    msg2.arg1 = lutBL2;
                    msg2.arg2 = display;
                    this.mDispColorHandler.sendMessage(msg2);
                    this.mCurHDRLutBLMap.replace(Integer.valueOf(display), Integer.valueOf(lutBL2));
                }
                this.mCurLutBLMap.replace(Integer.valueOf(display), Integer.valueOf(lutBL2));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setBrightnessStateForLut(int state, int display) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setBrightnessStateForLut(state, display);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public void updateColorCorrection(int mode, int level) {
        VSlog.d(TAG, "updateColorCorrection:" + mode + " level:" + level);
        if (level == 0) {
            mode = 0;
        }
        Message msg = this.mDispColorHandler.obtainMessage(7);
        msg.arg1 = mode;
        msg.arg2 = level;
        this.mDispColorHandler.sendMessage(msg);
    }

    public void updateColorCorrectionDelayed(int mode, int level, int delayMillis) {
        VSlog.d(TAG, "updateColorCorrectionDelayed:" + mode + " level:" + level);
        if (level == 0) {
            mode = 0;
        }
        Message msg = this.mDispColorHandler.obtainMessage(7);
        msg.arg1 = mode;
        msg.arg2 = level;
        this.mDispColorHandler.sendMessageDelayed(msg, delayMillis);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setColorCorrection(int mode, int level) {
        if (this.mVinfDispColor != null) {
            float factor = 0.0f;
            if (mode == 14) {
                mode += 2048;
                factor = level;
            } else if (mode != 0) {
                if (level < 9) {
                    factor = level;
                    mode += 2048;
                } else {
                    factor = 1.0f;
                }
            }
            try {
                this.mVinfDispColor.setColorCorrection(mode, factor);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public static int getCurrentShellTempure() throws IOException {
        StringBuilder sb;
        int realtemp = -1;
        BufferedReader br = null;
        try {
            try {
                File f = new File(FILE_PATH_SHELL_TEMPURE);
                br = new BufferedReader(new FileReader(f));
                String getline = br.readLine();
                if (getline != null) {
                    String[] str = getline.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (str.length > 2) {
                        realtemp = Integer.parseInt(str[2]) / 1000;
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "get shell Tempure error : " + e.getMessage());
                try {
                    br.close();
                } catch (Exception e2) {
                    e = e2;
                    sb = new StringBuilder();
                    VSlog.e(TAG, sb.append(" BufferedReader close failed ").append(e.getMessage()).toString());
                    return realtemp;
                }
            }
            try {
                br.close();
            } catch (Exception e3) {
                e = e3;
                sb = new StringBuilder();
                VSlog.e(TAG, sb.append(" BufferedReader close failed ").append(e.getMessage()).toString());
                return realtemp;
            }
            return realtemp;
        } catch (Throwable th) {
            try {
                br.close();
            } catch (Exception e4) {
                VSlog.e(TAG, " BufferedReader close failed " + e4.getMessage());
            }
            throw th;
        }
    }

    private void initDispGrayscaleCompensation() throws JSONException {
        if (VivoLcmUtils.isFileExist(LOW_GRAYSCALE_VC_FILE_PATCH)) {
            String fileContent = VivoLcmUtils.readJson(LOW_GRAYSCALE_VC_FILE_PATCH);
            if (fileContent != null) {
                try {
                    JSONObject obj = new JSONObject(fileContent);
                    JSONArray DBVarray = obj.getJSONArray("DBV");
                    for (int i = 0; i < DBVarray.length(); i++) {
                        this.mDBVintervalList.add(Integer.valueOf(DBVarray.getInt(i)));
                    }
                    this.mBrightnessMax = this.mDBVintervalList.get(DBVarray.length() - 1).intValue();
                    JSONArray DBVTempArray = obj.getJSONArray("tempure");
                    for (int i2 = 0; i2 < DBVTempArray.length(); i2++) {
                        this.mTempureIntervalList.add(Integer.valueOf(DBVTempArray.getInt(i2)));
                    }
                } catch (JSONException e) {
                    VSlog.e(TAG, "parse json file error " + e);
                }
            } else {
                VSlog.d(TAG, "failed to open file /vendor/etc/vivo_display/LowGrayscaleVisualCompensation.json");
            }
        } else {
            VSlog.d(TAG, "file /vendor/etc/vivo_display/LowGrayscaleVisualCompensation.jsonnot exist");
        }
        synchronized (this.mGrayscaleCompensationLock) {
            if (this.mGrayscaleCompensationState == 0) {
                Message msg = this.mDispColorHandler.obtainMessage(8);
                this.mDispColorHandler.sendMessageDelayed(msg, 60000L);
                this.mGrayscaleCompensationState = 1;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDispGrayscaleCompensationValue() throws IOException {
        int dbv = this.mCurBrightness;
        int tempure = getCurrentShellTempure();
        int dbvLevel = 0;
        Iterator<Integer> it = this.mDBVintervalList.iterator();
        while (it.hasNext()) {
            Integer dbv_i = it.next();
            if (dbv_i.intValue() > dbv) {
                break;
            } else {
                dbvLevel++;
            }
        }
        int templevel = 1;
        Iterator<Integer> it2 = this.mTempureIntervalList.iterator();
        while (it2.hasNext()) {
            Integer temp_i = it2.next();
            if (temp_i.intValue() > tempure) {
                break;
            } else {
                templevel++;
            }
        }
        this.mDBVtempureCount++;
        if (dbvLevel != this.mCurDBVlevel || templevel != this.mCurTempureLevel) {
            if (this.mCurDBVlevel != 0) {
                recordDLGCdata(this.mCurDBVlevel - 1, this.mCurTempureLevel - 1, this.mDBVtempureCount * 60);
            }
            this.mDBVtempureCount = 0;
            this.mCurDBVlevel = dbvLevel;
            this.mCurTempureLevel = templevel;
        }
        if (dbv != 0) {
            Message msg = this.mDispColorHandler.obtainMessage(8);
            this.mDispColorHandler.sendMessageDelayed(msg, 60000L);
        } else {
            synchronized (this.mGrayscaleCompensationLock) {
                this.mGrayscaleCompensationState = 0;
            }
        }
    }

    private void recordDLGCdata(int dbvLevelIndex, int tempLevelIndex, int duration) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.updateLowGrayscaleVisualCompensation(dbvLevelIndex, tempLevelIndex, duration);
                VSlog.d(TAG, "recordDLGCdata " + dbvLevelIndex + "  " + tempLevelIndex + "  " + duration);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:59:0x022e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setColorTemperature(boolean r39, boolean r40, float r41, float r42, int r43) {
        /*
            Method dump skipped, instructions count: 562
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.VivoDispColor.setColorTemperature(boolean, boolean, float, float, int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setColorTemperature$0(int type, ValueAnimator animator) {
        double[] coordinate = (double[]) animator.getAnimatedValue();
        this.mAnimationInterval++;
        if (this.mAnimationInterval % 3 == 0 && this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setColorTemperatureV2(true, 1, coordinate[0], coordinate[1], type);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setColorTemperature$1(int type, ValueAnimator animator) {
        double[] coordinate = (double[]) animator.getAnimatedValue();
        this.mAnimationInterval++;
        if (this.mAnimationInterval % 3 == 0 && this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setColorTemperatureV2(true, 1, coordinate[0], coordinate[1], type);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
    }

    public void setColorTemperatureCoordinate(boolean enable, boolean animated, float x, float y, int colorMode) {
        Message msg = this.mDispColorHandler.obtainMessage(11);
        Bundle bundle = new Bundle();
        bundle.putBoolean(VivoMultiLandsConstants.CLIENT_ENABLE, enable);
        bundle.putBoolean("animated", animated);
        bundle.putFloat("coordinate_x", x);
        bundle.putFloat("coordinate_y", y);
        bundle.putInt("colorMode", colorMode);
        msg.setData(bundle);
        this.mDispColorHandler.sendMessage(msg);
        updateColorTemperatureToSensor();
    }

    private void updateColorTemperatureToSensor() {
        synchronized (this.mColorTemperatureUpdateLock) {
            if (this.mNeedUpdateColorTemperatureToSensor) {
                Message msg = this.mDispColorHandler.obtainMessage(12);
                this.mDispColorHandler.sendMessageDelayed(msg, 1000L);
                this.mNeedUpdateColorTemperatureToSensor = false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendColorTemperatureToSensor() throws RemoteException {
        synchronized (this.mColorTemperatureUpdateLock) {
            this.mNeedUpdateColorTemperatureToSensor = true;
        }
        double[] RGB = new double[0];
        if (this.mVinfDispColor != null) {
            try {
                RGB = this.mVinfDispColor.getColorTempareture();
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
        VSlog.d(TAG, "sendColorTemperatureToSensor  RGB.length" + RGB.length);
        if (RGB.length == 3) {
            sendRGBtoSensor(RGB[0], RGB[1], RGB[2]);
        }
    }

    private void sendRGBtoSensor(double R, double G, double B) {
        IBinder sensor = ServiceManager.getService("sensorservice");
        if (sensor != null) {
            Parcel data = Parcel.obtain();
            data.writeDouble(R);
            data.writeDouble(G);
            data.writeDouble(B);
            try {
                try {
                    VSlog.d(TAG, "sendColorTemperatureToSensor" + R + VivoWmsFoldUiUtil.COMMA_SEPARATOR + G + VivoWmsFoldUiUtil.COMMA_SEPARATOR + B);
                    sensor.transact(1001, data, null, 1);
                } catch (Exception e) {
                    VSlog.e(TAG, "Failed to sendColorTemperatureToSensor");
                }
            } finally {
                data.recycle();
            }
        }
    }

    public void registerSttDataCallback(ISttDataCallback callback) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.registerSttDataCallback(callback);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void unRegisterSttDataCallback() {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.unRegisterSttDataCallback();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    class DispColorBrightnessCallback implements IBrightnessCallback {
        DispColorBrightnessCallback() {
        }

        @Override // com.android.server.display.common.callback.IBrightnessCallback
        public void onBrightnessChanged(int display, int brightness) {
            VivoDispColor.this.onBrightnessChangedForDispColor(brightness, display == 0);
        }

        @Override // com.android.server.display.common.callback.IBrightnessCallback
        public void onBrightnessNitChanged(int display, double brightnessNit) {
        }
    }

    private final class DispColorHandler extends Handler {
        private DispColorHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws RemoteException, IOException {
            switch (msg.what) {
                case 5:
                    int puState = msg.arg1;
                    int display = msg.arg2;
                    VivoDispColor.this.setBrightnessStateForLut(puState, display);
                    break;
                case 6:
                    int mode = msg.arg1;
                    int display2 = msg.arg2;
                    VivoDispColor.this.setPartialUpdateEnable(mode, display2);
                    break;
                case 7:
                    int mode2 = msg.arg1;
                    int factor = msg.arg2;
                    VivoDispColor.this.setColorCorrection(mode2, factor);
                    break;
                case 8:
                    VivoDispColor.this.updateDispGrayscaleCompensationValue();
                    break;
                case 9:
                    int sharpness = msg.arg1;
                    VivoDispColor.this.setSharpnessState(sharpness);
                    break;
                case 10:
                    int sharpness2 = msg.arg1;
                    int partialUpdate = msg.arg2;
                    VivoDispColor.this.setSharpnessAndPartialUpdateState(sharpness2, partialUpdate);
                    break;
                case 11:
                    Bundle bundle = msg.getData();
                    boolean enable = bundle.getBoolean(VivoMultiLandsConstants.CLIENT_ENABLE);
                    boolean animated = bundle.getBoolean("animated");
                    Float x = Float.valueOf(bundle.getFloat("coordinate_x"));
                    Float y = Float.valueOf(bundle.getFloat("coordinate_y"));
                    int colorMode = bundle.getInt("colorMode");
                    VivoDispColor.this.setColorTemperature(enable, animated, x.floatValue(), y.floatValue(), colorMode);
                    break;
                case 12:
                    VivoDispColor.this.sendColorTemperatureToSensor();
                    break;
                case 13:
                    VivoDispColor.this.stopDeburnin();
                    break;
                case 14:
                    VivoDispColor.this.clearDeburnInCountData();
                    break;
                case 15:
                    int temp = msg.arg1;
                    VivoDispColor.this.updatePUstateListener(temp);
                    break;
                case 16:
                    int freq = msg.arg1;
                    VivoDispColor.this.onBatteryTemperatureChanged(freq);
                    break;
                case 17:
                    int freq2 = msg.arg1;
                    VivoDispColor.this.updateDbiFrequency(freq2);
                    break;
            }
        }
    }

    private static class VintfHalCache implements Supplier<IVivoDispColorAdapter>, IBinder.DeathRecipient {
        private IBinder mBinder;
        private IVivoDispColorAdapter mInstance;

        private VintfHalCache() {
            this.mInstance = null;
            this.mBinder = null;
        }

        @Override // java.util.function.Supplier
        public synchronized IVivoDispColorAdapter get() {
            if (this.mInstance == null) {
                this.mBinder = Binder.allowBlocking(ServiceManager.getService("vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter/default"));
                if (this.mBinder != null) {
                    this.mInstance = IVivoDispColorAdapter.Stub.asInterface(this.mBinder);
                    try {
                        this.mBinder.linkToDeath(this, 0);
                    } catch (RemoteException e) {
                        VSlog.e(VivoDispColor.TAG, "Unable to register DeathRecipient for " + this.mInstance);
                    }
                } else {
                    VSlog.d(VivoDispColor.TAG, "IVivoDispColorAdapter mBinder == null");
                }
            }
            return this.mInstance;
        }

        @Override // android.os.IBinder.DeathRecipient
        public synchronized void binderDied() {
            this.mInstance = null;
            this.mBinder.unlinkToDeath(this, 0);
        }
    }

    static class ColorCoordinatesValueAnimator extends ValueAnimator {
        private double[] max;
        private double[] min;

        ColorCoordinatesValueAnimator() {
        }

        public static ColorCoordinatesValueAnimator ofCoordinates(ColorCoordinatesEvaluator evaluator, Object... values) {
            ColorCoordinatesValueAnimator anim = new ColorCoordinatesValueAnimator();
            anim.setObjectValues(values);
            anim.setEvaluator(evaluator);
            if (values == null || values.length == 0) {
                return null;
            }
            double[] m = (double[]) values[0];
            anim.min = new double[m.length];
            anim.max = new double[m.length];
            for (int i = 0; i < m.length; i++) {
                anim.min[i] = 3.4028234663852886E38d;
                anim.max[i] = 1.401298464324817E-45d;
            }
            return anim;
        }

        public void updateMinMaxComponents() {
            double[] value = (double[]) getAnimatedValue();
            if (value == null) {
                return;
            }
            for (int i = 0; i < value.length; i++) {
                this.min[i] = Math.min(this.min[i], value[i]);
                this.max[i] = Math.max(this.max[i], value[i]);
            }
        }

        public double[] getMin() {
            return this.min;
        }

        public double[] getMax() {
            return this.max;
        }
    }

    private static class ColorCoordinatesEvaluator implements TypeEvaluator<double[]> {
        private final double[] mResultCoordinates;

        private ColorCoordinatesEvaluator() {
            this.mResultCoordinates = new double[2];
        }

        @Override // android.animation.TypeEvaluator
        public double[] evaluate(float fraction, double[] startValue, double[] endValue) {
            for (int i = 0; i < this.mResultCoordinates.length; i++) {
                this.mResultCoordinates[i] = MathUtils.lerp((float) startValue[i], (float) endValue[i], fraction);
            }
            return this.mResultCoordinates;
        }
    }

    public void setPUICstateListener(PartialUpdateICstateListener listener) {
        this.mPUICstatelistener.add(listener);
    }

    public void setDitherLevel(int displayId, int level) {
        if (this.mVinfDispColor != null) {
            try {
                this.mVinfDispColor.setDitherLevel(displayId, level);
                return;
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return;
            }
        }
        VSlog.e(TAG, "mVinfDispColor == null");
    }
}
