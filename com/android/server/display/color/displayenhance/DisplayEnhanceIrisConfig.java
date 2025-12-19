package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.os.Handler;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.ServiceSpecificException;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.FgThread;
import com.android.server.display.brightness.VivoIrisBrightness;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.NoSuchElementException;
import vendor.pixelworks.hardware.display.ContentSamples;
import vendor.pixelworks.hardware.display.IIris;
import vendor.pixelworks.hardware.display.IIrisCallback;
import vendor.pixelworks.hardware.display.V1_0.IIris;
import vendor.pixelworks.hardware.display.V1_0.IIrisCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DisplayEnhanceIrisConfig {
    public static final int DISPLAY_ENHANCE_HDR = 2;
    public static final int DISPLAY_ENHANCE_MEMC = 1;
    public static final int DISPLAY_ENHANCE_NONE = 0;
    public static final int DISPLAY_MODE_BYPASS = 1;
    private static final int DISPLAY_MODE_CMD = 56;
    public static final int DISPLAY_MODE_NORMAL = 0;
    private static final int MEMC_MODE_CMD = 258;
    private static final int MEMC_MODE_DUAL = 40;
    private static final int MEMC_MODE_NONE = 0;
    private static final int MEMC_MODE_SINGLE = 10;
    private static final int MEMC_WINDOW_CMD = 17;
    private static final int PQ_PARAMETER_CMD = 74;
    private static final int RESULT_SUCCESS = 0;
    private static final int SDR2HDR_MODE_CMD = 267;
    public static final int SDR2HDR_MODE_GAME = 3;
    public static final int SDR2HDR_MODE_NONE = 0;
    public static final int SDR2HDR_MODE_PICTURE = 1;
    public static final int SDR2HDR_MODE_VIDEO = 2;
    public static final int SDR2HDR_MODE_VIDEO_SOFTWARE = 4;
    private static final String TAG = "DisplayEnhanceIrisConfig";
    public static final String VIVO_DISPLAY_ENHANCE_STATUS = "vivo_display_enhance_state";
    private Context mContext;
    private int mCookie;
    private static volatile boolean mInPqParameterState = false;
    private static volatile DisplayEnhanceIrisConfig mIrisConfig = null;
    private static VivoIrisBrightness mVivoIrisBrightness = null;
    private static IIris mAidlIrisService = null;
    private static vendor.pixelworks.hardware.display.V1_0.IIris mHidlIrisService = null;
    private int mDisplayEnhanceStatus = 0;
    private long mTimeStartMemc = 0;
    private long mTimeStartHdr = 0;
    private int mSdr2HdrMode = 0;
    private int mMemcMode = 0;
    private volatile int mDisplayMode = 1;
    private vendor.pixelworks.hardware.display.V1_0.IIris mIrisService = null;
    private int[] DEFAULT_PQ_PARAMETERS = {0, 128, 50, 0};
    private HidlIrisCallback mHidlIrisCallback = new HidlIrisCallback();
    private AidlIrisCallback mAidlIrisCallback = new AidlIrisCallback();
    private Handler mHandler = new Handler(FgThread.get().getLooper());

    private DisplayEnhanceIrisConfig(Context context) {
        this.mContext = context;
        registerCallback();
        if (LcmFeature.mSupportSmoothBrightness) {
            mVivoIrisBrightness = VivoIrisBrightness.getInstance(context, this);
        }
    }

    public static DisplayEnhanceIrisConfig getInstance(Context context) {
        if (mIrisConfig == null) {
            synchronized (DisplayEnhanceIrisConfig.class) {
                if (mIrisConfig == null) {
                    mIrisConfig = new DisplayEnhanceIrisConfig(context);
                }
            }
        }
        if (mIrisConfig == null) {
            VSlog.e(TAG, "getInstance mIrisConfig is null");
        }
        return mIrisConfig;
    }

    public static synchronized DisplayEnhanceIrisConfig getExistInstance() {
        return mIrisConfig;
    }

    public void setUp(int userHandle) {
        if (mVivoIrisBrightness != null) {
            mVivoIrisBrightness.setUp(userHandle);
        }
    }

    public void tearDown() {
        if (mVivoIrisBrightness != null) {
            mVivoIrisBrightness.tearDown();
        }
    }

    public void onStartUser(int userHandle) {
        if (mVivoIrisBrightness != null) {
            mVivoIrisBrightness.onStartUser(userHandle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void putDisplayEnhanceStatusSetting(int value) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_ENHANCE_STATUS, value, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getDisplayEnhanceStatusSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_ENHANCE_STATUS, 0, -2);
        return value;
    }

    class HidlIrisCallback extends IIrisCallback.Stub {
        HidlIrisCallback() {
        }

        @Override // vendor.pixelworks.hardware.display.V1_0.IIrisCallback
        public void onFeatureChanged(int type, ArrayList<Integer> values) throws RemoteException {
            if (values.size() > 0) {
                int value = DisplayEnhanceIrisConfig.this.getDisplayEnhanceStatusSetting();
                if (type == 13 && values.get(0).intValue() == 255) {
                    value |= 1;
                } else if (type == 13 && values.get(0).intValue() == 254) {
                    value &= -2;
                } else if ((type == 514 || type == 82) && values.size() > 1 && DisplayEnhanceIrisConfig.mVivoIrisBrightness != null) {
                    DisplayEnhanceIrisConfig.mVivoIrisBrightness.setCurSmoothBrightness(values.get(1).intValue());
                }
                DisplayEnhanceIrisConfig.this.putDisplayEnhanceStatusSetting(value);
                return;
            }
            VSlog.d(DisplayEnhanceIrisConfig.TAG, "onFeatureChanged: " + type);
        }
    }

    class AidlIrisCallback extends IIrisCallback.Stub {
        AidlIrisCallback() {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onFeatureChanged(int type, int[] values) throws RemoteException {
            if (values.length > 0) {
                VSlog.d(DisplayEnhanceIrisConfig.TAG, "onFeatureChanged: " + type + "=" + values[0]);
                int value = DisplayEnhanceIrisConfig.this.getDisplayEnhanceStatusSetting();
                if (type == 13 && values[0] == 255) {
                    value |= 1;
                } else if (type == 13 && values[0] == 254) {
                    value &= -2;
                } else if ((type == 514 || type == 82) && values.length > 1 && DisplayEnhanceIrisConfig.mVivoIrisBrightness != null) {
                    DisplayEnhanceIrisConfig.mVivoIrisBrightness.setCurSmoothBrightness(values[1]);
                }
                DisplayEnhanceIrisConfig.this.putDisplayEnhanceStatusSetting(value);
                return;
            }
            VSlog.d(DisplayEnhanceIrisConfig.TAG, "onFeatureChanged: " + type);
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onRefreshRequested(long display) throws RemoteException {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public int onCalibratePatternChanged(long display, int pattern) throws RemoteException {
            return 0;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onDisplayPowerChanged(long display, int mode) throws RemoteException {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public ContentSamples onContentSamplingRequested(long display, int action, long maxFrames) {
            return null;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public int getInterfaceVersion() {
            return 1;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public String getInterfaceHash() {
            return "02c8c5526cbde39f502b3bf8cccaf196c81de25f";
        }
    }

    public static int getService() {
        if (mAidlIrisService != null) {
            return 0;
        }
        try {
            mAidlIrisService = IIris.Stub.asInterface(ServiceManager.waitForDeclaredService(IIris.DESCRIPTOR + "/default"));
        } catch (Exception e) {
        }
        if (mAidlIrisService != null || mHidlIrisService != null) {
            return 0;
        }
        try {
            mHidlIrisService = vendor.pixelworks.hardware.display.V1_0.IIris.getService();
        } catch (Exception e2) {
            VSlog.e(TAG, "hasVivoFeature hidl get exception", e2);
        }
        if (mHidlIrisService != null) {
            return 0;
        }
        return -1;
    }

    public void registerCallback() {
        this.mCookie = (Process.myPid() << 16) + Process.myTid();
        int ret = getService();
        if (ret == -1) {
            VSlog.e(TAG, "can't get IIris service");
            return;
        }
        try {
            if (mAidlIrisService != null) {
                mAidlIrisService.registerCallback(this.mCookie, this.mAidlIrisCallback);
            } else if (mHidlIrisService != null) {
                mHidlIrisService.registerCallback2(this.mCookie, this.mHidlIrisCallback);
            }
        } catch (RemoteException e) {
            VSlog.e(TAG, "Call IIris API failed", e);
        } catch (NoSuchElementException e2) {
            VSlog.e(TAG, "Access IIris failed", e2);
        } catch (Exception e3) {
            VSlog.e(TAG, "IIris service get exception", e3);
        }
    }

    private void updateDisplayMode(int displayMode) throws InterruptedException {
        if (this.mDisplayMode != displayMode) {
            setDisplayMode(displayMode);
            try {
                Thread.sleep(20L);
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
            int verifyDisplayMode = getDisplayMode();
            if (verifyDisplayMode != displayMode) {
                setDisplayMode(displayMode);
            }
            VSlog.d(TAG, "Update display mode to " + displayMode);
        }
    }

    public int irisConfigureSet(int type, int[] values, int count) {
        int ret;
        int verifyDisplayMode;
        if (values == null) {
            VSlog.e(TAG, "Parameter exception, values=" + values);
            return -1;
        }
        if (values.length != count) {
            VSlog.e(TAG, "Parameter exception, values_len=" + values.length + ", count=" + count);
            return -1;
        }
        int ret2 = getService();
        if (ret2 == -1) {
            VSlog.e(TAG, "can't get IIris service");
            return -1;
        }
        if (267 != type || count != 2) {
            if (74 != type && count == 4 && !Arrays.equals(values, this.DEFAULT_PQ_PARAMETERS)) {
                mInPqParameterState = true;
                VSlog.d(TAG, "Set PQ state to true");
                updateDisplayMode(0);
            } else if ((267 != type && count == 2 && values[0] == 3 && values[1] == 0) || (74 == type && count == 4 && Arrays.equals(values, this.DEFAULT_PQ_PARAMETERS))) {
                mInPqParameterState = false;
                VSlog.d(TAG, "set PQ state to false");
            }
        } else {
            try {
                if (values[1] < 10) {
                    if (74 != type) {
                    }
                    if (267 != type) {
                        mInPqParameterState = false;
                        VSlog.d(TAG, "set PQ state to false");
                    } else {
                        mInPqParameterState = false;
                        VSlog.d(TAG, "set PQ state to false");
                    }
                }
                mInPqParameterState = true;
                VSlog.d(TAG, "Set PQ state to true");
                updateDisplayMode(0);
            } catch (ServiceSpecificException e) {
                VSlog.e(TAG, "IIris service return error code" + e.errorCode);
                return -1;
            } catch (RemoteException e2) {
                VSlog.e(TAG, "Access IIris failed", e2);
                return -1;
            } catch (Exception e3) {
                VSlog.e(TAG, "IIris service get exception", e3);
                return -1;
            }
        }
        if (56 == type && (verifyDisplayMode = getDisplayMode()) == values[0]) {
            this.mDisplayMode = values[0];
            VSlog.d(TAG, "Display mode is already set to " + verifyDisplayMode);
            return 0;
        }
        ArrayList<Integer> v = new ArrayList<>(count);
        for (int i : values) {
            v.add(Integer.valueOf(i));
        }
        if (mAidlIrisService != null) {
            ret = mAidlIrisService.irisConfigureSet(type, values);
        } else if (mHidlIrisService != null) {
            ret = mHidlIrisService.irisConfigureSet(type, v);
        } else {
            ret = -1;
        }
        if (ret == 0 && 56 == type) {
            this.mDisplayMode = values[0];
            VSlog.d(TAG, "Record display mode, cmd type " + type + ", mode " + this.mDisplayMode);
        } else if (ret != 0) {
            VSlog.e(TAG, "irisConfigureSet failed, cmd type " + type);
        }
        return ret;
    }

    public int irisConfigureGet(int type, int[] values, int count) {
        if (values == null) {
            VSlog.e(TAG, "Parameter exception, values=" + values);
            return -1;
        }
        if (values.length != count) {
            VSlog.e(TAG, "Parameter exception, values_len=" + values.length + ", count=" + count);
            return -1;
        }
        int ret = getService();
        if (ret == -1) {
            VSlog.e(TAG, "can't get IIris service");
            return -1;
        }
        try {
            ArrayList<Integer> v = new ArrayList<>(count);
            for (int i : values) {
                v.add(Integer.valueOf(i));
            }
            if (mAidlIrisService != null) {
                int[] outValues = mAidlIrisService.irisConfigureGet(type, values);
                int len = Math.min(values.length, outValues.length);
                for (int i2 = 0; i2 < len; i2++) {
                    values[i2] = outValues[i2];
                }
                if (mInPqParameterState && 267 == type && values.length > 0 && values[0] == 0) {
                    values[0] = 74;
                    VSlog.d(TAG, "In PQ state, return query value " + values[0]);
                }
                int ret2 = 0;
                if (outValues.length == 0) {
                    VSlog.e(TAG, "Failed to excute query cmd type " + type);
                    ret2 = -1;
                }
                return ret2;
            }
            if (mHidlIrisService != null) {
                final C1hidlRet hidlRet = new C1hidlRet();
                mHidlIrisService.irisConfigureGet(type, v, new IIris.irisConfigureGetCallback() { // from class: com.android.server.display.color.displayenhance.DisplayEnhanceIrisConfig.1
                    @Override // vendor.pixelworks.hardware.display.V1_0.IIris.irisConfigureGetCallback
                    public void onValues(int result, ArrayList<Integer> values2) {
                        hidlRet.rc = result;
                        hidlRet.v = values2;
                    }
                });
                int len2 = Math.min(values.length, hidlRet.v.size());
                for (int i3 = 0; i3 < len2; i3++) {
                    values[i3] = hidlRet.v.get(i3).intValue();
                }
                if (mInPqParameterState && 267 == type && len2 > 0 && values[0] == 0) {
                    values[0] = 74;
                    VSlog.d(TAG, "In PQ state, return query value " + values[0]);
                }
                int ret3 = hidlRet.rc;
                return ret3;
            }
            return -1;
        } catch (ServiceSpecificException e) {
            VSlog.e(TAG, "IIris service return error code" + e.errorCode);
            return -1;
        } catch (RemoteException e2) {
            VSlog.e(TAG, "Access IIris failed", e2);
            return -1;
        } catch (Exception e3) {
            VSlog.e(TAG, "IIris service get exception", e3);
            return -1;
        }
    }

    /* renamed from: com.android.server.display.color.displayenhance.DisplayEnhanceIrisConfig$1aidlRet, reason: invalid class name */
    class C1aidlRet {
        int[] rValues;
        int rc;

        public C1aidlRet(int retValue, int[] values) {
            this.rc = -1;
            this.rc = retValue;
            this.rValues = values;
        }
    }

    /* renamed from: com.android.server.display.color.displayenhance.DisplayEnhanceIrisConfig$1hidlRet, reason: invalid class name */
    class C1hidlRet {
        ArrayList<Integer> v = null;
        int rc = -1;

        C1hidlRet() {
        }
    }

    public void setDisplayMode(int mode) {
        if (this.mDisplayMode == mode) {
            return;
        }
        VSlog.d(TAG, "setDisplayMode: " + mode);
        int[] displayMode = {mode};
        int result = irisConfigureSet(56, displayMode, displayMode.length);
        if (result == 0 && mode == 1) {
            mInPqParameterState = false;
            VSlog.d(TAG, "Disaplay mode is set to bypass state. Set PQ state to " + mInPqParameterState);
        }
    }

    public static boolean getPqParameterState() {
        return mInPqParameterState;
    }

    public int getDisplayMode() {
        int[] displayMode = new int[1];
        irisConfigureGet(56, displayMode, displayMode.length);
        VSlog.d(TAG, "getDisplayMode: " + displayMode[0]);
        return displayMode[0];
    }

    private void setMemcMode(int mode) {
        if (this.mMemcMode == mode) {
            return;
        }
        if (this.mMemcMode == 0 && mode != 0) {
            this.mTimeStartMemc = System.currentTimeMillis();
        } else if (this.mMemcMode != 0 && mode == 0) {
            long now = System.currentTimeMillis();
            long cost = now - this.mTimeStartMemc;
            long last = SystemProperties.getLong(LcmProperty.MEMC_ACCU_TIME, 0L);
            long total = last + cost;
            SystemProperties.set(LcmProperty.MEMC_ACCU_TIME, Long.toString(total));
            VSlog.d(TAG, "memc run duration: total=" + total + ", this=" + cost + ", last=" + last);
        }
        this.mMemcMode = mode;
        VSlog.d(TAG, "setMemcMode: " + mode);
        int[] memcMode = {mode};
        irisConfigureSet(258, memcMode, memcMode.length);
    }

    private boolean displayEnhanceModeStatus(int mode) {
        return mode == 2 || mode == 4;
    }

    public int getMemcMode() {
        int[] memcMode = new int[1];
        irisConfigureGet(258, memcMode, memcMode.length);
        VSlog.d(TAG, "getMemcMode:" + memcMode[0]);
        if (memcMode[0] == 10) {
            return 1;
        }
        return memcMode[0] == 40 ? 2 : 0;
    }

    public void setMemcWindowEnable(boolean enable) {
        VSlog.d(TAG, "setMemcWindowEnable: " + enable);
        int[] memcWindow = new int[1];
        memcWindow[0] = enable ? 5 : 0;
        irisConfigureSet(17, memcWindow, memcWindow.length);
    }

    public void setSdr2HdrMode(int mode) {
        if (this.mSdr2HdrMode == mode) {
            return;
        }
        if (this.mSdr2HdrMode == 0 && displayEnhanceModeStatus(mode)) {
            this.mTimeStartHdr = System.currentTimeMillis();
        } else if (displayEnhanceModeStatus(this.mSdr2HdrMode) && mode == 0) {
            long now = System.currentTimeMillis();
            long cost = now - this.mTimeStartHdr;
            long last = SystemProperties.getLong(LcmProperty.SDR2HDR_ACCU_TIME, 0L);
            long total = cost + last;
            SystemProperties.set(LcmProperty.SDR2HDR_ACCU_TIME, Long.toString(total));
            VSlog.d(TAG, "sdr2hdr run duration: total=" + total + ", this=" + cost + ", last=" + last);
        }
        this.mSdr2HdrMode = mode;
        VSlog.d(TAG, "setSdr2HdrMode: " + mode);
        int[] sdr2HdrMode = {3, mode};
        irisConfigureSet(267, sdr2HdrMode, sdr2HdrMode.length);
    }

    public int getSdr2HdrMode() {
        int[] sdr2HdrMode = new int[1];
        irisConfigureGet(267, sdr2HdrMode, sdr2HdrMode.length);
        VSlog.d(TAG, "getSdr2HdrMode: " + sdr2HdrMode[0]);
        return sdr2HdrMode[0];
    }

    public void setIrisStateMachine(int state, int value) {
        int memcMode = 0;
        int hdrMode = 0;
        VSlog.d(TAG, "setIrisStateMachine: state=" + state + ", value=" + value);
        if (state == 1) {
            if (value == 1) {
                memcMode = 10;
                this.mDisplayEnhanceStatus |= 1;
            } else if (value == 2) {
                memcMode = 40;
                this.mDisplayEnhanceStatus |= 1;
            } else {
                memcMode = 0;
                this.mDisplayEnhanceStatus &= -2;
            }
        } else if (state == 2) {
            if (value != 0) {
                this.mDisplayEnhanceStatus |= 2;
            } else {
                this.mDisplayEnhanceStatus &= -3;
            }
            hdrMode = value;
        } else {
            this.mDisplayEnhanceStatus = 0;
        }
        if (this.mDisplayEnhanceStatus != 0 && hdrMode != 4) {
            setDisplayMode(0);
        }
        if (state == 2) {
            setSdr2HdrMode(hdrMode);
        }
        if (state == 1) {
            setMemcMode(memcMode);
        }
        if (this.mDisplayEnhanceStatus == 0 && this.mDisplayMode != 1 && getSdr2HdrMode() == 0) {
            setDisplayMode(1);
        }
    }

    public boolean setIrisStateForUD(boolean bEnable, int brightness) {
        if (mVivoIrisBrightness != null) {
            return mVivoIrisBrightness.setIrisStateForUD(bEnable, brightness);
        }
        return false;
    }

    public boolean setIrisBrightness(int brightness, int brightnessMode) {
        if (mVivoIrisBrightness != null) {
            return mVivoIrisBrightness.setIrisBrightness(brightness, brightnessMode);
        }
        return false;
    }

    public boolean setIrisBrightnessV2(int brightness, int brightnessMode) {
        if (mVivoIrisBrightness != null) {
            return mVivoIrisBrightness.setIrisBrightnessV2(brightness, brightnessMode);
        }
        return false;
    }

    public synchronized int mapToLcmBrightness(int brightness) {
        if (mVivoIrisBrightness == null) {
            return -1;
        }
        return mVivoIrisBrightness.mapToLcmBrightness(brightness);
    }

    public synchronized int mapToIrisBrightness(int brightness) {
        if (mVivoIrisBrightness == null) {
            return -1;
        }
        return mVivoIrisBrightness.mapToIrisBrightness(brightness);
    }
}
