package com.vivo.sensor.sarpower;

import android.content.Context;
import android.os.SystemProperties;
import android.telephony.VivoTelephonyManager;
import com.android.server.display.common.config.LcmProperty;
import java.io.PrintWriter;
import vendor.vivoservices.x.com.google.common.base.Ascii;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class VivoSarPowerStateController {
    protected static final byte ACTION_SAR_POWER_FALL_DSI_0 = 0;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_1 = 1;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_10 = 10;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_11 = 11;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_12 = 12;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_13 = 13;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_14 = 14;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_2 = 2;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_3 = 3;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_4 = 4;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_5 = 5;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_6 = 6;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_7 = 7;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_8 = 8;
    protected static final byte ACTION_SAR_POWER_FALL_DSI_9 = 9;
    private static final int AUDIO = 3;
    protected static final int BOARD_VERSION_VALUE = 30;
    private static final int CALL_HOLD_SIDE = 18;
    private static final int ENDC = 13;
    private static final int GAME = 14;
    private static final int GSM_CALLING_STATE = 34;
    private static final int LIDHALL = 15;
    private static final int PHONESTATE = 17;
    private static final int PROMIMITY = 0;
    private static final int SAR_A = 4;
    private static final int SAR_A_CS0 = 5;
    private static final int SAR_A_CS1 = 6;
    private static final int SAR_A_CS2 = 7;
    private static final int SAR_B = 8;
    private static final int SAR_B_CS0 = 9;
    private static final int SAR_B_CS1 = 10;
    private static final int SAR_B_CS2 = 11;
    private static final int SAR_REGISTER_FAILED_VALUE = 31;
    private static final int SAR_SENSOR_EXIST = 32;
    private static final int SATELLITE = 16;
    private static final int SETSARINFO = 88;
    protected static final String TAG = "SarPowerStateService";
    protected static final byte USE_SAR_CODE = 0;
    protected static final byte USE_SAR_SENSOR_A = 1;
    protected static final byte USE_SAR_SENSOR_AB = 3;
    protected static final byte USE_SAR_SENSOR_B = 2;
    private static final int WIFI = 12;
    protected boolean isUnderFactoryMode;
    protected byte mATCommandDsi;
    protected boolean mAdaptHall;
    protected int mAudioState;
    protected int mBoardVersionValueState;
    protected boolean mBootForceSarNear;
    protected int mCallHoldSide;
    protected int mCardOneState;
    protected int mCardTwoState;
    protected int mENDCState;
    protected boolean mForceUpdateState;
    protected int mFrequencyNSA;
    protected int mFrequencySA;
    protected int mFrequencySoftAp;
    protected int mFrequencyWifi;
    protected int mGameMode;
    protected int mGsmCallingState;
    protected boolean mHasOneCard;
    protected boolean mHasTwoCard;
    protected boolean mIgnoreRfdetect;
    protected int mLastCardState;
    protected int mLastSarPowerState;
    protected int mLidHallState;
    protected boolean mNeedReset;
    protected int mPhoneState;
    protected int mProximityState;
    protected int mSAR_A_CS0_state;
    protected int mSAR_A_CS1_state;
    protected int mSAR_A_CS2_state;
    protected int mSAR_A_state;
    protected int mSAR_B_CS0_state;
    protected int mSAR_B_CS1_state;
    protected int mSAR_B_CS2_state;
    protected int mSAR_B_state;
    protected int mSarPowerRfDetectState;
    protected int mSarRegisterFailedState;
    protected int mSarSensorExist;
    protected boolean mSatellite;
    protected int mSatelliteState;
    protected int mScreenState;
    protected int mSetSarInfo;
    protected boolean mUseCallHoldSide;
    protected int mWIFIState;
    protected boolean mfbdSarRptByPemSlpMode;
    protected int sarChannelNum;
    protected int sarSensorNum;
    protected boolean useGameMode;
    private VivoTelephonyManager vtm;
    protected static int SAR_ForceNear = 1;
    protected static int SAR_ForceFar = 2;
    protected static int SAR_UnKonwnStatus = -1;
    protected static int SAR_I2CError = 255;
    protected static int Audio_handsetwork = 1;
    protected static int Audio_speakerwork = 0;
    protected static int Prox_Use_1 = 0;
    protected static int Prox_NoUse_0 = 5;
    protected static final String model = SystemProperties.get("ro.vivo.product.model", "unkown").toLowerCase();
    protected static final boolean eu = SystemProperties.get("persist.vivo.sar.aera", "unkown").toLowerCase().equals("eu");
    private static boolean supportSar = SystemProperties.get("persist.vivo.phone.sarpower", "Have_sarpower").equals("Have_sarpower");
    private static String sarUeventPath = "DEVPATH=/devices/virtual/sarpower/sar-power";
    protected boolean isOpenFrontCamera = false;
    private String PROP_FACTORY_MODE = LcmProperty.FACTORY_MODE;
    private String PROP_FACTORY_MODE_DISPLAY_SAR_VALUE = "persist.sys.vivo.displaydsi";
    private boolean isFactoryMode = SystemProperties.get(this.PROP_FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private boolean isDisplaySarValue = SystemProperties.get(this.PROP_FACTORY_MODE_DISPLAY_SAR_VALUE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    public abstract void dump(PrintWriter printWriter);

    public abstract void handleSarMessage(int i, int i2);

    public abstract boolean initialPowerState();

    public abstract void notifyDsiToWifi(byte b);

    public abstract void notifyDsiToWifi(byte b, byte b2);

    public abstract void notifySarPowerTest(int i);

    public abstract void registerResource();

    public VivoSarPowerStateController() {
        this.isUnderFactoryMode = this.isFactoryMode && !this.isDisplaySarValue;
        this.mSarPowerRfDetectState = -1;
        this.mProximityState = -1;
        this.mSAR_A_state = -1;
        this.mSAR_A_CS0_state = -1;
        this.mSAR_A_CS1_state = -1;
        this.mSAR_A_CS2_state = -1;
        this.mSAR_B_state = -1;
        this.mSAR_B_CS0_state = -1;
        this.mSAR_B_CS1_state = -1;
        this.mSAR_B_CS2_state = -1;
        this.mAudioState = 0;
        this.mWIFIState = 0;
        this.mGameMode = 0;
        this.mENDCState = -1;
        this.mBoardVersionValueState = -1;
        this.mSarRegisterFailedState = 0;
        this.mSarSensorExist = -1;
        this.mGsmCallingState = -1;
        this.sarSensorNum = 1;
        this.sarChannelNum = 0;
        this.mCallHoldSide = 0;
        this.mSetSarInfo = 0;
        this.mATCommandDsi = (byte) -1;
        this.mLastSarPowerState = -1;
        this.mLastCardState = -1;
        this.mScreenState = -1;
        this.mCardOneState = -1;
        this.mCardTwoState = -1;
        this.mFrequencyWifi = -1;
        this.mFrequencySoftAp = -1;
        this.mFrequencySA = -1;
        this.mFrequencyNSA = -1;
        this.mLidHallState = -1;
        this.mSatelliteState = 0;
        this.mPhoneState = 0;
        this.mForceUpdateState = false;
        this.mIgnoreRfdetect = false;
        this.mNeedReset = false;
        this.mHasOneCard = false;
        this.mHasTwoCard = false;
        this.useGameMode = false;
        this.mAdaptHall = false;
        this.mSatellite = false;
        this.mBootForceSarNear = false;
        this.mUseCallHoldSide = false;
        this.mfbdSarRptByPemSlpMode = false;
        this.vtm = null;
    }

    public static boolean isSupportSar() {
        return supportSar;
    }

    public boolean isAdaptHall() {
        return this.mAdaptHall;
    }

    public static String getUeventPath() {
        return sarUeventPath;
    }

    public void notifyStateChange(int state, int index) {
        switch (index) {
            case 0:
                this.mProximityState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 3:
                this.mAudioState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 4:
                this.mSAR_A_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 5:
                this.mSAR_A_CS0_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 6:
                this.mSAR_A_CS1_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 7:
                this.mSAR_A_CS2_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 8:
                this.mSAR_B_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 9:
                this.mSAR_B_CS0_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 10:
                this.mSAR_B_CS1_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 11:
                this.mSAR_B_CS2_state = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 12:
                if (state == 0) {
                    this.mWIFIState = 0;
                } else {
                    this.mWIFIState = 1;
                }
                setSarInfo(this.mSetSarInfo);
                break;
            case 13:
                this.mENDCState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 14:
                this.mGameMode = state;
                break;
            case 15:
                this.mLidHallState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 16:
                this.mSatelliteState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 17:
                this.mPhoneState = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 18:
                this.mCallHoldSide = state;
                setSarInfo(this.mSetSarInfo);
                break;
            case 30:
                this.mBoardVersionValueState = state;
                break;
            case 31:
                this.mSarRegisterFailedState = state;
                break;
            case 32:
                this.mSarSensorExist = state;
                break;
            case 34:
                this.mGsmCallingState = state;
                break;
            case 88:
                this.mSetSarInfo = state;
                setSarInfo(this.mSetSarInfo);
                VSlog.d(TAG, "setSarInfo for Apk state change to " + state);
                break;
        }
    }

    public void notifySarPowerRfDetectState(int sarRfDetectState) {
        if (!this.mIgnoreRfdetect) {
            VSlog.d(TAG, "mIgnoreRfdetect false");
            this.mSarPowerRfDetectState = sarRfDetectState;
        } else {
            VSlog.d(TAG, "Ignore sarRfDetectState");
        }
    }

    public void notifyScreenState(int screenState) {
        this.mScreenState = screenState;
    }

    public void notifyCardState(boolean isCardOne, int state) {
        if (isCardOne) {
            this.mCardOneState = state;
        } else {
            this.mCardTwoState = state;
        }
        setSarInfo(this.mSetSarInfo);
    }

    public void notifyBootCompleted() {
        this.mLastSarPowerState = -1;
    }

    public void notifyForceUpdateState() {
        this.mForceUpdateState = true;
    }

    public void notifyNeedReset() {
        this.mNeedReset = true;
    }

    public void notifyCardInsert(boolean isCardOne, boolean state) {
        if (isCardOne) {
            this.mHasOneCard = state;
        } else {
            this.mHasTwoCard = state;
        }
    }

    public void setSarInfo(int flag) {
        if (flag == 1) {
            try {
                SystemProperties.set("sys.sar.zx.mSarInfo", String.valueOf(this.mWIFIState) + " " + String.valueOf(this.mAudioState) + " " + String.valueOf(this.mProximityState) + " " + String.valueOf(this.mENDCState) + " " + String.valueOf(this.mSAR_A_state) + " " + String.valueOf(this.mSAR_A_CS0_state) + " " + String.valueOf(this.mSAR_A_CS1_state) + " " + String.valueOf(this.mSAR_A_CS2_state) + " " + String.valueOf(this.mSAR_B_state) + " " + String.valueOf(this.mSAR_B_CS0_state) + " " + String.valueOf(this.mSAR_B_CS1_state) + " " + String.valueOf(this.mSAR_B_CS2_state) + " " + String.valueOf(this.mCardOneState) + " " + String.valueOf(this.mCardTwoState) + " " + String.valueOf(this.mLidHallState) + " " + String.valueOf(this.mSatelliteState) + " " + String.valueOf(this.mPhoneState));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void notifyServiceStateChanged() {
    }

    public void notifyWifiFrequency(int frequency) {
        this.mFrequencyWifi = frequency;
    }

    public void notifySoftApFrequency(int frequency) {
        this.mFrequencySoftAp = frequency;
    }

    public void notifyNetworkSANrarfcn(int frequencySA) {
        this.mFrequencySA = frequencySA;
    }

    public void notifyNetworkNSANrarfcn(int frequencyNSA) {
        this.mFrequencyNSA = frequencyNSA;
    }

    public boolean isSupportWifiFrequency() {
        return false;
    }

    public void setATCommandDsi(Byte atCommandDsi) {
        this.mATCommandDsi = atCommandDsi.byteValue();
    }

    public boolean bootForceSarNear() {
        return this.mBootForceSarNear;
    }

    public boolean useCallHoldSide() {
        return this.mUseCallHoldSide;
    }

    public boolean fbdSarRptByPemSlpMode() {
        return this.mfbdSarRptByPemSlpMode;
    }

    public byte processStateChange() {
        if (this.sarSensorNum == 2) {
            byte powerState = doubleSarSensorProcess();
            return powerState;
        }
        if (this.mUseCallHoldSide) {
            byte powerState2 = callHoldSideProcess();
            return powerState2;
        }
        if (this.mSatellite || this.sarChannelNum == 3) {
            byte powerState3 = satelliteSarProcess();
            return powerState3;
        }
        if (this.mAdaptHall) {
            if (this.sarChannelNum == 0) {
                byte powerState4 = noSarhallProcess();
                return powerState4;
            }
            if (this.sarChannelNum == 1) {
                byte powerState5 = singleSarChannelHallProcess();
                return powerState5;
            }
            if (this.sarChannelNum != 2) {
                return (byte) 0;
            }
            byte powerState6 = doubleSarChannelHallProcess();
            return powerState6;
        }
        if (this.sarChannelNum == 0) {
            byte powerState7 = sarCodeProcess();
            return powerState7;
        }
        if (this.sarChannelNum == 1) {
            byte powerState8 = singleSarChannelProcess();
            return powerState8;
        }
        byte powerState9 = doubleSarChannelProcess();
        return powerState9;
    }

    private byte noSarhallProcess() {
        byte powerState = 1;
        byte powerStateToWifi = 2;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 1 && this.mWIFIState == 0 && (this.mLidHallState == -1 || this.mLidHallState == 0)) {
            powerState = 1;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 0 && this.mWIFIState == 0 && (this.mLidHallState == -1 || this.mLidHallState == 0)) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 9;
                powerStateToWifi = 0;
            } else {
                powerState = 2;
                powerStateToWifi = 0;
            }
        } else if (this.mAudioState == 1 && this.mWIFIState == 1 && (this.mLidHallState == -1 || this.mLidHallState == 0)) {
            powerState = 3;
            powerStateToWifi = 4;
        } else if (this.mAudioState == 0 && this.mWIFIState == 1 && (this.mLidHallState == -1 || this.mLidHallState == 0)) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 10;
                powerStateToWifi = 2;
            } else {
                powerState = 4;
                powerStateToWifi = 2;
            }
        } else if (this.mAudioState == 1 && this.mWIFIState == 0 && this.mLidHallState == 1) {
            powerState = 5;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 0 && this.mWIFIState == 0 && this.mLidHallState == 1) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 11;
                powerStateToWifi = 0;
            } else {
                powerState = 6;
                powerStateToWifi = 0;
            }
        } else if (this.mAudioState == 1 && this.mWIFIState == 1 && this.mLidHallState == 1) {
            powerState = 7;
            powerStateToWifi = 3;
        } else if (this.mAudioState == 0 && this.mWIFIState == 1 && this.mLidHallState == 1) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 12;
                powerStateToWifi = 1;
            } else {
                powerState = 8;
                powerStateToWifi = 1;
            }
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    private byte doubleSarChannelHallProcess() {
        byte powerState = 1;
        byte powerStateToWifi = 2;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 0 && (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus)) {
            powerState = 1;
            powerStateToWifi = 2;
        } else if (this.mLidHallState == -1 || this.mLidHallState == 0) {
            if (this.mAudioState == 1) {
                if (this.mWIFIState == 0) {
                    powerState = 2;
                    powerStateToWifi = 0;
                } else {
                    powerState = 3;
                    powerStateToWifi = 4;
                }
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
                powerState = 4;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
                powerState = 5;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
                powerState = 6;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
                powerState = 7;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 1) {
                powerState = 8;
                powerStateToWifi = 2;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 1) {
                powerState = 9;
                powerStateToWifi = 2;
            } else if (this.mSAR_A_CS0_state == 5 && ((this.mSAR_A_CS1_state == 0 || this.mSAR_A_CS1_state == 5) && this.mWIFIState == 1)) {
                powerState = 10;
                powerStateToWifi = 2;
            }
        } else if (this.mLidHallState == 1) {
            if (this.mAudioState == 1) {
                if (this.mWIFIState == 0) {
                    powerState = 11;
                    powerStateToWifi = 0;
                } else {
                    powerState = 12;
                    powerStateToWifi = 3;
                }
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
                powerState = 13;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
                powerState = 14;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
                powerState = Ascii.SI;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
                powerState = 16;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 1) {
                powerState = 17;
                powerStateToWifi = 1;
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 1) {
                powerState = Ascii.DC2;
                powerStateToWifi = 1;
            } else if (this.mSAR_A_CS0_state == 5 && ((this.mSAR_A_CS1_state == 0 || this.mSAR_A_CS1_state == 5) && this.mWIFIState == 1)) {
                powerState = 19;
                powerStateToWifi = 1;
            }
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    private byte sarCodeProcess() {
        byte powerState = 7;
        byte powerStateToWifi = 4;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mSarPowerRfDetectState == 1) {
            if (this.mAudioState == 1 && this.mWIFIState == 0) {
                powerState = 1;
                powerStateToWifi = 0;
            } else if (this.mAudioState == 0 && this.mWIFIState == 0) {
                powerState = 2;
                powerStateToWifi = 0;
            } else if (this.mAudioState == 1 && this.mWIFIState == 1) {
                powerState = 3;
                powerStateToWifi = 4;
            } else if (this.mAudioState == 0 && this.mWIFIState == 1) {
                powerState = 4;
                powerStateToWifi = 2;
            }
        } else if (this.mAudioState == 1 && this.mWIFIState == 0) {
            powerState = 5;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 1 && this.mWIFIState == 1) {
            powerState = 7;
            powerStateToWifi = 4;
        } else if (this.mAudioState == 0 && this.mWIFIState == 0) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 9;
                powerStateToWifi = 0;
            } else {
                powerState = 6;
                powerStateToWifi = 0;
            }
        } else if (this.mAudioState == 0 && this.mWIFIState == 1) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 10;
                powerStateToWifi = 2;
            } else {
                powerState = 8;
                powerStateToWifi = 2;
            }
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    private byte singleSarChannelProcess() {
        byte powerState;
        byte powerStateToWifi;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 1) {
            if (this.mWIFIState == 0) {
                powerState = 2;
                powerStateToWifi = 0;
            } else {
                powerState = 3;
                powerStateToWifi = 4;
            }
        } else if (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSarRegisterFailedState == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError) {
            powerState = 1;
            powerStateToWifi = 2;
        } else if (this.mSAR_A_state == 5 && this.mWIFIState == 0) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 8;
                powerStateToWifi = 0;
            } else {
                powerState = 7;
                powerStateToWifi = 0;
            }
        } else if (this.mSAR_A_state == 5 && this.mWIFIState == 1) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 10;
                powerStateToWifi = 2;
            } else {
                powerState = 6;
                powerStateToWifi = 2;
            }
        } else if (this.mSAR_A_state == 0 && this.mWIFIState == 0) {
            if (this.useGameMode && this.mGameMode == 1) {
                powerState = 9;
                powerStateToWifi = 0;
            } else {
                powerState = 4;
                powerStateToWifi = 0;
            }
        } else if (this.useGameMode && this.mGameMode == 1) {
            powerState = 11;
            powerStateToWifi = 2;
        } else {
            powerState = 5;
            powerStateToWifi = 2;
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    private byte doubleSarChannelProcess() {
        byte powerState = 1;
        byte powerStateToWifi = 2;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 1) {
            if (this.mWIFIState == 0) {
                powerState = 2;
                powerStateToWifi = 0;
            } else {
                powerState = 3;
                powerStateToWifi = 4;
            }
        } else if (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus) {
            powerState = 1;
            powerStateToWifi = 2;
        } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
            powerState = 4;
            powerStateToWifi = 0;
        } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
            powerState = 5;
            powerStateToWifi = 0;
        } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 0) {
            powerState = 6;
            powerStateToWifi = 0;
        } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 0) {
            powerState = 7;
            powerStateToWifi = 0;
        } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mWIFIState == 1) {
            powerState = 8;
            powerStateToWifi = 2;
        } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mWIFIState == 1) {
            powerState = 9;
            powerStateToWifi = 2;
        } else if (this.mSAR_A_CS0_state == 5 && ((this.mSAR_A_CS1_state == 0 || this.mSAR_A_CS1_state == 5) && this.mWIFIState == 1)) {
            powerState = 10;
            powerStateToWifi = 2;
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    private byte callHoldSideProcess() {
        byte powerState = 1;
        if (this.isUnderFactoryMode) {
            powerState = 0;
        } else {
            if (this.mAudioState == 1) {
                if (this.mCallHoldSide == 1) {
                    powerState = (byte) (this.mWIFIState == 0 ? 4 : 7);
                } else if (this.mCallHoldSide == 2) {
                    powerState = (byte) (this.mWIFIState == 0 ? 3 : 6);
                } else {
                    powerState = (byte) (this.mWIFIState == 0 ? 2 : 5);
                }
            } else if (this.mSatelliteState != 0 && this.mPhoneState != 0) {
                if (this.mSAR_A_state == 5) {
                    powerState = 8;
                } else {
                    powerState = this.mWIFIState == 0 ? (byte) 9 : (byte) 10;
                }
            } else if (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus) {
                powerState = 1;
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 11 : 19);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 12 : 20);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 13 : 21);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 14 : 22);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 15 : 23);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 16 : 24);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 17 : 25);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 18 : 26);
            }
        }
        VSlog.e(TAG, "callHoldSideProcess powerState = " + ((int) powerState));
        return powerState;
    }

    private byte doubleSarSensorProcess() {
        byte powerState = 1;
        if (this.isUnderFactoryMode) {
            powerState = 0;
        } else {
            if (this.mAudioState == 1) {
                if (this.mCallHoldSide == 1) {
                    powerState = (byte) (this.mWIFIState == 0 ? 4 : 7);
                } else if (this.mCallHoldSide == 2) {
                    powerState = (byte) (this.mWIFIState == 0 ? 3 : 6);
                } else {
                    powerState = (byte) (this.mWIFIState == 0 ? 2 : 5);
                }
            } else if (this.mSatelliteState != 0 && this.mPhoneState != 0) {
                if (this.mSAR_A_CS0_state == 5) {
                    powerState = 8;
                } else {
                    powerState = this.mWIFIState == 0 ? (byte) 9 : (byte) 10;
                }
            } else if (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSAR_B_state == SAR_UnKonwnStatus || this.mSAR_B_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus) {
                powerState = 1;
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_B_CS0_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 11 : 19);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_B_CS0_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 12 : 20);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_B_CS0_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 13 : 21);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_B_CS0_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 14 : 22);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_B_CS0_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 15 : 23);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_B_CS0_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 16 : 24);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_B_CS0_state == 5) {
                powerState = (byte) (this.mWIFIState == 0 ? 17 : 25);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_B_CS0_state == 0) {
                powerState = (byte) (this.mWIFIState == 0 ? 18 : 26);
            }
        }
        VSlog.e(TAG, "doubleSarSensorProcess powerState = " + ((int) powerState));
        return powerState;
    }

    private byte satelliteSarProcess() {
        byte powerState = 1;
        if (this.isUnderFactoryMode) {
            powerState = 0;
        } else if (this.mAudioState == 1) {
            powerState = (byte) (this.mWIFIState == 1 ? 3 : 2);
        } else {
            if (this.mSatelliteState != 0 && this.mPhoneState != 0) {
                if (this.mSAR_A_CS0_state == 5) {
                    powerState = 4;
                } else {
                    powerState = (byte) (this.mWIFIState == 1 ? 6 : 5);
                }
            } else if (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus) {
                powerState = 1;
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 1 ? 15 : 7);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 1 ? 16 : 8);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 1 ? 17 : 9);
            } else if (this.mSAR_A_CS0_state == 5 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 1 ? 18 : 10);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 1 ? 19 : 11);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 5 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 1 ? 20 : 12);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 5) {
                powerState = (byte) (this.mWIFIState == 1 ? 21 : 13);
            } else if (this.mSAR_A_CS0_state == 0 && this.mSAR_A_CS1_state == 0 && this.mSAR_A_CS2_state == 0) {
                powerState = (byte) (this.mWIFIState == 1 ? 22 : 14);
            }
        }
        VSlog.e(TAG, "satelliteSarProcess powerState = " + ((int) powerState));
        return powerState;
    }

    private byte singleSarChannelHallProcess() {
        byte powerState = 1;
        byte powerStateToWifi = 2;
        if (this.isUnderFactoryMode) {
            powerState = 0;
            powerStateToWifi = 0;
        } else if (this.mAudioState == 0 && (this.mSAR_A_state == SAR_UnKonwnStatus || this.mSAR_A_state == SAR_I2CError || this.mSarRegisterFailedState == SAR_UnKonwnStatus)) {
            powerState = 1;
        } else if (this.mLidHallState == -1 || this.mLidHallState == 0) {
            if (this.mAudioState == 1) {
                if (this.mWIFIState == 0) {
                    powerState = 2;
                    powerStateToWifi = 0;
                } else {
                    powerState = 3;
                    powerStateToWifi = 4;
                }
            } else if (this.mSAR_A_CS0_state == 5 && this.mWIFIState == 0) {
                powerState = 4;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mWIFIState == 0) {
                powerState = 5;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mWIFIState == 1) {
                powerState = 6;
            } else if (this.mSAR_A_CS0_state == 5 && this.mWIFIState == 1) {
                powerState = 7;
            }
        } else if (this.mLidHallState == 1) {
            if (this.mAudioState == 1) {
                if (this.mWIFIState == 0) {
                    powerState = 8;
                    powerStateToWifi = 0;
                } else {
                    powerState = 9;
                    powerStateToWifi = 4;
                }
            } else if (this.mSAR_A_CS0_state == 5 && this.mWIFIState == 0) {
                powerState = 10;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mWIFIState == 0) {
                powerState = 11;
                powerStateToWifi = 0;
            } else if (this.mSAR_A_CS0_state == 0 && this.mWIFIState == 1) {
                powerState = 12;
            } else if (this.mSAR_A_CS0_state == 5 && this.mWIFIState == 1) {
                powerState = 13;
            }
        }
        notifyDsiToWifi(powerStateToWifi, powerState);
        return powerState;
    }

    public void sendSatelliteAtCommand(int dsi, Context context) {
        StringBuilder sb;
        if (this.mSatellite && this.mSatelliteState == 1) {
            try {
                try {
                    if (this.vtm == null && context != null) {
                        this.vtm = VivoTelephonyManager.getInstance(context);
                    }
                    ret = this.vtm != null ? this.vtm.setSatelliteSarDsi(true, dsi) : -1;
                    sb = new StringBuilder();
                } catch (Exception e) {
                    VSlog.e(TAG, "sendSatelliteAtCommand fail " + e);
                    sb = new StringBuilder();
                }
                VSlog.e(TAG, sb.append("sendSatelliteAtCommand result ").append(ret).toString());
            } catch (Throwable th) {
                VSlog.e(TAG, "sendSatelliteAtCommand result -1");
                throw th;
            }
        }
    }

    public boolean isSupportSattlite() {
        return this.mSatellite;
    }
}
