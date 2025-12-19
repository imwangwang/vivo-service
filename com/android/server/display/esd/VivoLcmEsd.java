package com.android.server.display.esd;

import android.content.Context;
import android.content.Intent;
import android.hardware.SensorEvent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import com.android.server.display.common.callback.IAccelerometerSensorCallback;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.callback.IProximitySensorCallback;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoPowerState;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmEsd implements IPowerStateCallback, IVivoDisplayStateCallback, IProximitySensorCallback, IAccelerometerSensorCallback {
    public static final int MAIN_DISPLAY = 0;
    private static final int MSG_DISPLAY_CHANGE = 4;
    private static final int MSG_POWER_OFF = 3;
    private static final int MSG_POWER_ON = 2;
    private static final int MSG_SENSOR_CHANGE = 1;
    public static final int SECOND_DISPLAY = 1;
    private static final int SENSOR_TYPE_LCM_ESDCHECK = 66567;
    private static final int STATE_DISPLAY0_OFF_DISPLAY1_OFF = 0;
    private static final int STATE_DISPLAY0_OFF_DISPLAY1_ON = 1;
    private static final int STATE_DISPLAY0_ON_DISPLAY1_OFF = 2;
    private static final int STATE_DISPLAY0_ON_DISPLAY1_ON = 3;
    private static final int STATE_UNKNOWN = -1;
    private static final String TAG = "VivoLcmEsd";
    private final Context mContext;
    private int mInitResult;
    private VivoLcmEsdNode[] mLcmEsdNodes;
    private static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.ESD_DEBUG);
    private static String mAlgoUnderStr = LcmProperty.getString(LcmProperty.VIVO_PROXIMITY);
    private static final boolean mDisableEsd = LcmProperty.getBoolean(LcmProperty.DISABLE_ESD);
    private static final boolean mEnableEsd = LcmProperty.getBoolean(LcmProperty.ENABLE_ESD);
    private static volatile VivoLcmEsd mVivoLcmEsd = null;
    private boolean mNoProximity = false;
    private boolean mPreferAcc = false;
    private boolean mCheckPs = false;
    private boolean mPowerOn = true;
    private final Object mLock = new Object();
    private EsdHandler mEsdHandler = null;
    private HandlerThread mEsdThread = null;
    private boolean mEsdEnable = false;
    private LcmSensorManager mLcmSensorManager = null;
    private boolean mNear = false;
    private boolean mDown = false;
    private int mDeviceState = -1;

    private VivoLcmEsd(Context context) {
        this.mInitResult = 0;
        VSlog.d(TAG, "create VivoLcmEsd");
        this.mContext = context;
        this.mInitResult = init();
        if (this.mInitResult != 0) {
            VSlog.e(TAG, "VivoLcmEsd init failed");
        }
    }

    public static VivoLcmEsd getInstance(Context context) {
        if (mVivoLcmEsd == null) {
            synchronized (VivoLcmEsd.class) {
                if (mVivoLcmEsd == null) {
                    mVivoLcmEsd = new VivoLcmEsd(context);
                }
            }
        }
        if (mVivoLcmEsd == null) {
            VSlog.e(TAG, "getInstance mVivoLcmSre is null");
        }
        return mVivoLcmEsd;
    }

    public static synchronized VivoLcmEsd getExistInstance() {
        return mVivoLcmEsd;
    }

    private class VivoLcmEsdNode {
        private boolean mCheckEnable;
        private int mCurState;
        private int mDisplayId;
        private int mEsdCheckEnable;
        private int mInitResult;
        private int mLastState;

        private VivoLcmEsdNode(int displayId) {
            this.mLastState = 0;
            this.mCurState = 0;
            this.mEsdCheckEnable = 0;
            this.mCheckEnable = false;
            this.mInitResult = 0;
            this.mDisplayId = displayId;
            this.mInitResult = init();
        }

        private int init() {
            String esd_en_str;
            if (this.mDisplayId == 0) {
                esd_en_str = VivoLcmUtils.readKernelNode(LcmContext.LCM_ESD_CHECK_EN_NODE);
            } else {
                esd_en_str = VivoLcmUtils.readKernelNode(LcmContext.LCM_SECOND_ESD_CHECK_EN_NODE);
            }
            if (esd_en_str != null) {
                String esd_en_str2 = esd_en_str.replace("\n", "");
                int iLen = esd_en_str2.length() <= 2 ? esd_en_str2.length() : 2;
                try {
                    this.mEsdCheckEnable = Integer.parseInt(esd_en_str2.substring(0, iLen), 10);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
            int iLen2 = this.mDisplayId;
            if (iLen2 != 0 && this.mEsdCheckEnable == 1) {
                VSlog.d(VivoLcmEsd.TAG, "This product enable second esd check!");
            }
            if (this.mEsdCheckEnable == 0 && !VivoLcmEsd.mEnableEsd) {
                VSlog.e(VivoLcmEsd.TAG, "This product have not enable esd check for display=" + this.mDisplayId);
                return -2;
            }
            VivoLcmEsd.this.onPowerOn();
            return 0;
        }

        private int deInit() {
            return 0;
        }

        public int getInitResult() {
            return this.mInitResult;
        }

        public boolean setState(int state) {
            if (state == this.mCurState) {
                return false;
            }
            this.mCurState = state;
            return true;
        }

        public int getState() {
            return this.mCurState;
        }

        public boolean setLastState(int state) {
            if (state == this.mLastState) {
                return false;
            }
            this.mLastState = state;
            return true;
        }

        public int getLastState() {
            return this.mLastState;
        }

        public int getEsdCheckEnable() {
            return this.mEsdCheckEnable;
        }

        public void writeEsdNode(boolean enable) {
            if (this.mDisplayId == 0) {
                if (this.mCheckEnable != enable) {
                    VSlog.d(VivoLcmEsd.TAG, "Write /sys/lcm/vivo_esd_check_ps to " + (enable ? "1" : "0"));
                    VivoLcmUtils.writeKernelNode(LcmContext.LCM_ESD_CHECK_NODE, enable ? "1" : "0");
                    this.mCheckEnable = enable;
                    return;
                }
                return;
            }
            if (this.mDisplayId == 1 && this.mCheckEnable != enable) {
                VSlog.d(VivoLcmEsd.TAG, "Write /sys/lcm1/vivo_esd_check_ps to " + (enable ? "1" : "0"));
                VivoLcmUtils.writeKernelNode(LcmContext.LCM_SECOND_ESD_CHECK_NODE, enable ? "1" : "0");
                this.mCheckEnable = enable;
            }
        }

        public int readEsdNode() {
            if (this.mDisplayId == 0) {
                String esdString = VivoLcmUtils.readKernelNode(LcmContext.LCM_ESD_CHECK_NODE);
                try {
                    return Integer.parseInt(esdString);
                } catch (Exception e) {
                    VSlog.d(VivoLcmEsd.TAG, "parseInt main display esd error!");
                    return -1;
                }
            }
            if (this.mDisplayId != 1) {
                return -1;
            }
            String esdString2 = VivoLcmUtils.readKernelNode(LcmContext.LCM_SECOND_ESD_CHECK_NODE);
            try {
                return Integer.parseInt(esdString2);
            } catch (Exception e2) {
                VSlog.d(VivoLcmEsd.TAG, "parseInt second display esd error!");
                return -1;
            }
        }
    }

    private int init() {
        if (this.mContext == null || mDisableEsd) {
            if (this.mContext == null) {
                VSlog.e(TAG, "mAppContext is null");
            }
            if (mDisableEsd) {
                VSlog.d(TAG, "force disable esd");
                return -1;
            }
            return -1;
        }
        if (LcmContext.mIsFoldable) {
            this.mLcmEsdNodes = new VivoLcmEsdNode[2];
            for (int i = 0; i < this.mLcmEsdNodes.length; i++) {
                this.mLcmEsdNodes[i] = new VivoLcmEsdNode(i);
            }
            if (this.mLcmEsdNodes[0].getInitResult() != 0 && this.mLcmEsdNodes[1].getInitResult() != 0) {
                return this.mLcmEsdNodes[0].getInitResult();
            }
        } else {
            this.mLcmEsdNodes = new VivoLcmEsdNode[1];
            for (int i2 = 0; i2 < this.mLcmEsdNodes.length; i2++) {
                this.mLcmEsdNodes[i2] = new VivoLcmEsdNode(i2);
            }
            if (this.mLcmEsdNodes[0].getInitResult() != 0) {
                return this.mLcmEsdNodes[0].getInitResult();
            }
        }
        this.mLcmSensorManager = LcmSensorManager.getInstance(this.mContext);
        if (this.mLcmSensorManager == null) {
            VSlog.e(TAG, "mLcmSensorManager is null");
            return -2;
        }
        if ("algo_under".equals(mAlgoUnderStr) || !this.mLcmSensorManager.isSupportProximitySensor()) {
            this.mNoProximity = true;
            if ("algo_under".equals(mAlgoUnderStr)) {
                VSlog.d(TAG, "It's algo under (screen under the infrared)");
            } else {
                VSlog.d(TAG, "It's not support Proximity Sensor");
            }
        }
        if (this.mLcmSensorManager.isLimitAcc()) {
            this.mPreferAcc = true;
        }
        VSlog.d(TAG, "mPreferAcc=" + this.mPreferAcc);
        startEsdThread();
        if (LcmContext.mIsFoldable) {
            onDisplayStateChanged(0, VivoDisplayState.getDisplayState(0));
            onDisplayStateChanged(4096, VivoDisplayState.getDisplayState(4096));
            VivoDisplayState.registerDisplayStateListener(this);
        } else {
            onPowerOn();
            VivoPowerState.registerPowerListener(this);
        }
        return 0;
    }

    public int deInit() {
        int iRet = 0;
        if (this.mInitResult != 0) {
            return this.mInitResult;
        }
        if (this.mEsdThread != null) {
            this.mEsdThread.quitSafely();
            try {
                this.mEsdThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
                iRet = -1;
            }
            this.mEsdThread = null;
        }
        setSensorStatus(false);
        if (LcmContext.mIsFoldable) {
            VivoDisplayState.unregisterDisplayStateListener(this);
        } else {
            VivoPowerState.unregisterPowerListener(this);
        }
        mVivoLcmEsd = null;
        return iRet;
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int displayId, int state) {
        if (this.mInitResult != 0) {
            return;
        }
        if (displayId == 0) {
            if (this.mLcmEsdNodes[0] != null) {
                boolean bSuccess = this.mLcmEsdNodes[0].setState(state);
                if (!bSuccess) {
                    return;
                }
            }
        } else if (displayId == 4096 && this.mLcmEsdNodes[1] != null) {
            boolean bSuccess2 = this.mLcmEsdNodes[1].setState(state);
            if (!bSuccess2) {
                return;
            }
        }
        boolean bSuccess3 = DEBUG;
        if (bSuccess3) {
            VSlog.d(TAG, "onDisplayStateChanged displayId=" + displayId + " state=" + state);
        }
        if (this.mEsdHandler != null) {
            if (state == 2 || state == 1) {
                Message msg = this.mEsdHandler.obtainMessage();
                msg.arg1 = displayId;
                msg.arg2 = state;
                msg.what = 4;
                this.mEsdHandler.removeMessages(1);
                this.mEsdHandler.sendMessage(msg);
            }
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
        if (DEBUG) {
            VSlog.d(TAG, "power on esd");
        }
        if (this.mInitResult == 0 && this.mEsdHandler != null) {
            this.mEsdHandler.removeMessages(1);
            this.mEsdHandler.sendEmptyMessage(2);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
        if (DEBUG) {
            VSlog.d(TAG, "power off esd");
        }
        if (this.mInitResult == 0 && this.mEsdHandler != null) {
            this.mEsdHandler.removeMessages(1);
            this.mEsdHandler.sendEmptyMessage(3);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    public int getEsdValue(int display) {
        if (this.mInitResult != 0) {
            return -1;
        }
        if (display == 0 && this.mLcmEsdNodes.length > 0) {
            return this.mLcmEsdNodes[0].readEsdNode();
        }
        if (display != 1 || this.mLcmEsdNodes.length <= 1) {
            return -1;
        }
        return this.mLcmEsdNodes[1].readEsdNode();
    }

    public boolean isSupportProximity() {
        return !this.mNoProximity;
    }

    private void startEsdThread() {
        VSlog.d(TAG, "startEsdThread");
        this.mEsdThread = new HandlerThread("VivoESDCheck");
        if (this.mEsdThread != null) {
            this.mEsdThread.start();
            this.mEsdHandler = new EsdHandler(this.mEsdThread.getLooper());
        }
    }

    private void stopEsdThread() {
        VSlog.d(TAG, "stopEsdThread");
        if (this.mEsdThread != null) {
            this.mEsdThread.quitSafely();
            try {
                this.mEsdThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mEsdThread = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String msgToString(int msg) {
        switch (msg) {
            case 1:
                return "MSG_LUX_CHANGE";
            case 2:
                return "MSG_POWER_ON";
            case 3:
                return "MSG_POWER_OFF";
            case 4:
                return "MSG_DISPLAY_CHANGE";
            default:
                return "unkown";
        }
    }

    private class EsdHandler extends Handler {
        public EsdHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (VivoLcmEsd.DEBUG) {
                VSlog.d(VivoLcmEsd.TAG, "handleMessage " + VivoLcmEsd.msgToString(msg.what));
            }
            switch (msg.what) {
                case 1:
                    VivoLcmEsd.this.handleSensorChange();
                    break;
                case 2:
                    VivoLcmEsd.this.handlePowerOn();
                    break;
                case 3:
                    VivoLcmEsd.this.handlePowerOff();
                    break;
                case 4:
                    VivoLcmEsd.this.handleDisplayChange(msg);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePowerOn() {
        if (DEBUG) {
            VSlog.d(TAG, "handlePowerOn");
        }
        this.mNear = false;
        this.mDown = false;
        this.mPowerOn = true;
        setSensorStatus(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePowerOff() {
        if (DEBUG) {
            VSlog.d(TAG, "handlePowerOff");
        }
        this.mPowerOn = false;
        setSensorStatus(false);
        updateEsdToLcmForPhone();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDisplayChange(Message msg) {
        int displayId = msg.arg1;
        int currentState = msg.arg2;
        if (DEBUG) {
            VSlog.d(TAG, "handleDisplayChange displayId=" + displayId + " currentState=" + currentState);
        }
        if (displayId == 0) {
            if (DEBUG) {
                VSlog.d(TAG, "handleDisplayChange mLastState[0]=" + this.mLcmEsdNodes[0].getLastState() + " to currentState=" + currentState);
            }
            if (this.mLcmEsdNodes[0] != null) {
                boolean bSuccess = this.mLcmEsdNodes[0].setLastState(currentState);
                if (bSuccess) {
                    updateDeviceState();
                    updateSensorStatus();
                    updateEsdToLcmForFoldable();
                    return;
                }
                return;
            }
            return;
        }
        if (displayId == 4096) {
            if (DEBUG) {
                VSlog.d(TAG, "handleDisplayChange mLastState[1]=" + this.mLcmEsdNodes[1].getLastState() + " to currentState=" + currentState);
            }
            if (this.mLcmEsdNodes[1] != null) {
                boolean bSuccess2 = this.mLcmEsdNodes[1].setLastState(currentState);
                if (bSuccess2) {
                    updateDeviceState();
                    updateSensorStatus();
                    updateEsdToLcmForFoldable();
                }
            }
        }
    }

    private void updateDeviceState() {
        int mainLastState = this.mLcmEsdNodes[0].getLastState();
        int secondLastState = this.mLcmEsdNodes[1].getLastState();
        if (mainLastState == 1 && secondLastState == 1) {
            this.mDeviceState = 0;
            return;
        }
        if (mainLastState == 1 && secondLastState == 2) {
            this.mDeviceState = 1;
            return;
        }
        if (mainLastState == 2 && secondLastState == 1) {
            this.mDeviceState = 2;
        } else if (mainLastState == 2 && secondLastState == 2) {
            this.mDeviceState = 3;
        } else {
            this.mDeviceState = -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSensorChange() {
        if (DEBUG) {
            VSlog.d(TAG, "handleSensorChange");
        }
        if (LcmContext.mIsFoldable) {
            updateEsdToLcmForFoldable();
        } else {
            updateEsdToLcmForPhone();
        }
    }

    private void updateEsdToLcmForPhone() {
        if (this.mCheckPs && ((!this.mNoProximity && !this.mNear) || !this.mDown || !this.mPowerOn)) {
            this.mLcmEsdNodes[0].writeEsdNode(false);
            this.mCheckPs = false;
        }
        if (this.mNoProximity) {
            if (!this.mCheckPs && this.mDown && this.mPowerOn) {
                this.mLcmEsdNodes[0].writeEsdNode(true);
                this.mCheckPs = true;
                return;
            }
            return;
        }
        if (!this.mCheckPs && this.mNear && this.mDown && this.mPowerOn) {
            this.mLcmEsdNodes[0].writeEsdNode(true);
            this.mCheckPs = true;
        }
    }

    private synchronized boolean updateSensorStatus() {
        boolean bMainCheckEnable = this.mLcmEsdNodes[0].getEsdCheckEnable() == 1;
        boolean bSecondCheckEnable = this.mLcmEsdNodes[1].getEsdCheckEnable() == 1;
        this.mNear = false;
        this.mDown = false;
        if (bSecondCheckEnable) {
            if (bMainCheckEnable) {
                if (DEBUG) {
                    VSlog.d(TAG, "updateSensorStatus For Double Screen");
                }
                switch (this.mDeviceState) {
                    case 0:
                        if (!this.mNoProximity) {
                            this.mLcmSensorManager.unregisterProximityListener(this);
                        }
                        this.mLcmSensorManager.unregisterAccelerometerListener(this);
                        break;
                    case 1:
                    case 3:
                        if (!this.mNoProximity) {
                            this.mLcmSensorManager.registerProximityListener(this);
                        }
                        this.mLcmSensorManager.registerAccelerometerListener(this);
                        break;
                    case 2:
                        if (!this.mNoProximity) {
                            this.mLcmSensorManager.unregisterProximityListener(this);
                        }
                        this.mLcmSensorManager.registerAccelerometerListener(this);
                        break;
                }
            } else {
                if (DEBUG) {
                    VSlog.d(TAG, "updateSensorStatus For Second Screen");
                }
                switch (this.mDeviceState) {
                    case 0:
                    case 2:
                        if (!this.mNoProximity) {
                            this.mLcmSensorManager.unregisterProximityListener(this);
                        }
                        this.mLcmSensorManager.unregisterAccelerometerListener(this);
                        break;
                    case 1:
                    case 3:
                        if (!this.mNoProximity) {
                            this.mLcmSensorManager.registerProximityListener(this);
                        }
                        this.mLcmSensorManager.registerAccelerometerListener(this);
                        break;
                }
            }
        }
        return true;
    }

    private void updateEsdToLcmForFoldable() {
        boolean bMainCheckEnable = this.mLcmEsdNodes[0].getEsdCheckEnable() == 1;
        boolean bSecondCheckEnable = this.mLcmEsdNodes[1].getEsdCheckEnable() == 1;
        if (bSecondCheckEnable) {
            if (bMainCheckEnable) {
                updateEsdForDoubleScreen();
            } else {
                updateEsdForSecondScreen();
            }
        }
    }

    private void updateEsdForSecondScreen() {
        if (DEBUG) {
            VSlog.d(TAG, "updateEsdForSecondScreen mDeviceState=" + this.mDeviceState);
            VSlog.d(TAG, " mNoProximity=" + this.mNoProximity + " mNear=" + this.mNear + " mDown=" + this.mDown);
        }
        switch (this.mDeviceState) {
            case 0:
            case 2:
                this.mLcmEsdNodes[1].writeEsdNode(false);
                break;
            case 1:
                if (this.mNoProximity) {
                    if (this.mDown) {
                        this.mLcmEsdNodes[1].writeEsdNode(true);
                    }
                } else if (this.mNear && this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(true);
                }
                if ((!this.mNoProximity && !this.mNear) || !this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(false);
                    break;
                }
                break;
            case 3:
                if (this.mNoProximity) {
                    if (!this.mDown) {
                        this.mLcmEsdNodes[1].writeEsdNode(true);
                    }
                } else if (this.mNear && !this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(true);
                }
                if ((!this.mNoProximity && !this.mNear) || this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(false);
                    break;
                }
                break;
        }
    }

    private void updateEsdForDoubleScreen() {
        if (DEBUG) {
            VSlog.d(TAG, "updateEsdForDoubleScreen mDeviceState=" + this.mDeviceState);
            VSlog.d(TAG, " mNoProximity=" + this.mNoProximity + " mNear=" + this.mNear + " mDown=" + this.mDown);
        }
        switch (this.mDeviceState) {
            case 0:
                this.mLcmEsdNodes[0].writeEsdNode(false);
                this.mLcmEsdNodes[1].writeEsdNode(false);
                break;
            case 1:
                this.mLcmEsdNodes[0].writeEsdNode(false);
                if (this.mNoProximity) {
                    if (this.mDown) {
                        this.mLcmEsdNodes[1].writeEsdNode(true);
                    }
                } else if (this.mNear && this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(true);
                }
                if ((!this.mNoProximity && !this.mNear) || !this.mDown) {
                    this.mLcmEsdNodes[1].writeEsdNode(false);
                    break;
                }
                break;
            case 2:
                if (this.mDown) {
                    this.mLcmEsdNodes[0].writeEsdNode(true);
                } else {
                    this.mLcmEsdNodes[0].writeEsdNode(false);
                }
                this.mLcmEsdNodes[1].writeEsdNode(false);
                break;
            case 3:
                if (this.mDown) {
                    this.mLcmEsdNodes[0].writeEsdNode(true);
                } else {
                    this.mLcmEsdNodes[0].writeEsdNode(false);
                }
                this.mLcmEsdNodes[1].writeEsdNode(false);
                break;
        }
    }

    private synchronized boolean setSensorStatus(boolean enable) {
        VSlog.d(TAG, "setSensorStatus mEsdEnable=" + this.mEsdEnable + " enable=" + enable + " mNoProximity=" + this.mNoProximity);
        if (this.mEsdEnable != enable) {
            if (enable) {
                if (!this.mNoProximity && !this.mPreferAcc) {
                    this.mLcmSensorManager.registerProximityListener(this);
                } else {
                    this.mLcmSensorManager.registerAccelerometerListener(this);
                }
                this.mEsdEnable = enable;
            } else {
                if (!this.mNoProximity) {
                    this.mLcmSensorManager.unregisterProximityListener(this);
                }
                this.mLcmSensorManager.unregisterAccelerometerListener(this);
                this.mEsdEnable = enable;
            }
        }
        return this.mEsdEnable;
    }

    @Override // com.android.server.display.common.callback.IProximitySensorCallback
    public void onProximitySensorChanged(SensorEvent event) {
        boolean bNear;
        synchronized (this.mLock) {
            boolean positive = false;
            float distance = event.values[0];
            if (distance >= 0.0f && distance < this.mLcmSensorManager.getProximityThreshold()) {
                positive = true;
            }
            boolean z = this.mNear;
            if (positive) {
                bNear = true;
            } else {
                bNear = false;
            }
            if (bNear != this.mNear) {
                VSlog.d(TAG, "onSensorChanged change mNear from " + this.mNear + " to " + bNear);
                this.mNear = bNear;
                this.mEsdHandler.removeMessages(1);
                this.mEsdHandler.sendEmptyMessage(1);
                if (!LcmContext.mIsFoldable && !this.mPreferAcc) {
                    if (bNear) {
                        this.mLcmSensorManager.registerAccelerometerListener(this);
                    } else {
                        this.mLcmSensorManager.unregisterAccelerometerListener(this);
                    }
                }
            }
            VSlog.d(TAG, "proximity positive is :" + positive);
        }
    }

    @Override // com.android.server.display.common.callback.IAccelerometerSensorCallback
    public void onAccelerometerSensorChanged(SensorEvent event) {
        boolean bDown;
        synchronized (this.mLock) {
            if (this.mLcmSensorManager.isLimitAcc()) {
                int x = (int) event.values[0];
                bDown = x == 1;
                VSlog.d(TAG, "onSensorChanged x=" + x);
            } else {
                float f = event.values[0];
                float f2 = event.values[1];
                float z = event.values[2];
                bDown = z < this.mLcmSensorManager.getAccelerometerThreshold();
            }
            if (bDown != this.mDown) {
                VSlog.d(TAG, "onSensorChanged change mDown from " + this.mDown + " to " + bDown);
                this.mDown = bDown;
                this.mEsdHandler.removeMessages(1);
                this.mEsdHandler.sendEmptyMessage(1);
            }
            if (!LcmContext.mIsFoldable && !this.mNoProximity && this.mPreferAcc) {
                if (bDown) {
                    this.mLcmSensorManager.registerProximityListener(this);
                } else {
                    this.mLcmSensorManager.unregisterProximityListener(this);
                }
            }
            if (DEBUG) {
                VSlog.d(TAG, "accelerometer down is :" + bDown);
            }
        }
    }
}
