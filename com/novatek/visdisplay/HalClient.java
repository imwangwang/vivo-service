package com.novatek.visdisplay;

import android.os.Parcel;
import android.os.SystemProperties;
import android.util.Log;
import com.android.server.display.common.config.LcmProperty;
import com.novatek.visdisplay.VisdisplaySetting;
import java.lang.ref.WeakReference;

/* loaded from: classes.dex */
public class HalClient {
    private static final String IVISDISPLAY_SERVICE = "com.novatek.IVisdisplay";
    private static final String TAG = "VisdisplaySetting_HIDLClient";
    private VisdisplaySetting VSObject;
    private WeakReference<VisdisplaySetting> mRef;

    HalClient(VisdisplaySetting VSObject) {
        this.VSObject = VSObject;
    }

    public void setOnEventListenerImp(boolean enable) {
        if (enable) {
            this.mRef = new WeakReference<>(this.VSObject);
            this.VSObject.enableListener(true, this.mRef);
        } else {
            this.VSObject.enableListener(false, null);
        }
    }

    public int getSceneModeImp(String strCommand) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        int nSenceMode = 0;
        try {
            Log.i(TAG, "getSenceMode ");
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(39);
            request.writeString("SE");
            request.writeString(strCommand);
            Log.i(TAG, "getSenceMode -> do invoke w/ command is [" + strCommand + "]");
            int ret = this.VSObject.invoke(request, reply);
            if (ret != 0) {
                Log.i(TAG, "getSenceMode fail");
            } else {
                nSenceMode = reply.readInt();
                Log.i(TAG, "getSenceMode success --> " + String.format("0x%08x", Integer.valueOf(nSenceMode)));
            }
            return nSenceMode;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setEnableDebugImp(int Enable) {
        Log.i(TAG, "enableDebug Enable is " + Enable);
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(1);
            request.writeString("IE");
            request.writeInt(Enable);
            Log.i(TAG, "enableDebug -> do invoke w/ Enable is " + Enable);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMC_InterpolationImp(int enInterpolationMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setMEMC_Interpolation start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(9);
            request.writeString("IE");
            request.writeInt(enInterpolationMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setColorLiteImp(VisdisplaySetting.ColorInfo ColorLiteInfor) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setColorLite start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(11);
            request.writeString("PIIIIIIE");
            request.writeParcelable(ColorLiteInfor, 0);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setCCEImp(int enCCEMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setCCE start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(12);
            request.writeString("IE");
            request.writeInt(enCCEMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setNR_ISOImp(int NRIso) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setNR_ISO start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(13);
            request.writeString("IE");
            request.writeInt(NRIso);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setBISTImp(int InvokeID, int param1, int param2, int param3, int param4, int param5, int param6, int param7, int param8, int param9, int param10) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setBIST start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(InvokeID);
            request.writeString("IIIIIIIIIIE");
            request.writeInt(param1);
            request.writeInt(param2);
            request.writeInt(param3);
            request.writeInt(param4);
            request.writeInt(param5);
            request.writeInt(param6);
            request.writeInt(param7);
            request.writeInt(param8);
            request.writeInt(param9);
            request.writeInt(param10);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int powerHWImp(int Enable) {
        Log.i(TAG, "enableHWPower Enable is " + Enable);
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(23);
            request.writeString("IE");
            request.writeInt(Enable);
            Log.i(TAG, "enableHWPower -> do invoke w/ Enable is " + Enable);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setLUT3DImp(int LUT3DMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setAISR start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(25);
            request.writeString("IE");
            request.writeInt(LUT3DMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setLUT3D9DataImp() {
        Log.i(TAG, "under Android 14, HIDL did not support setLUT3D9x9x9Imp, return 0");
        return 0;
    }

    public int setUIAlphaThresholdImp(int UIAlphaThresholdValue, int UIAlphaThresholdRatio) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setUIAlphaThreshold start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(26);
            request.writeString("IIE");
            request.writeInt(UIAlphaThresholdValue);
            request.writeInt(UIAlphaThresholdRatio);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setPCCImp(int PCCMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setPCC start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(28);
            request.writeString("IE");
            request.writeInt(PCCMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setDSIClockImp(int DSIClockMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setClock start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(29);
            request.writeString("IE");
            request.writeInt(DSIClockMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setLogOutImp(int Enable) {
        Log.i(TAG, "setLogOut Enable is " + Enable);
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(VisdisplaySetting.INVOKE_ID_TEST_SET_IC_LOG);
            request.writeString("IE");
            request.writeInt(Enable);
            Log.i(TAG, "setLogOut -> do invoke w/ Enable is " + Enable);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int getASICCameraCaseMixerReadyImp() {
        int ret;
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "getASICCameraCaseMixerReady start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(31);
            request.writeString("E");
            int ret2 = this.VSObject.invoke(request, reply);
            if (ret2 == 0) {
                Log.i(TAG, "getASICCameraCaseMixerReady  : success");
                ret = reply.readInt();
            } else {
                ret = -1;
            }
            Log.i(TAG, "getASICCameraCaseMixerReady  : Ready: (" + Integer.toHexString(ret) + ")");
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setSRGainDisplayImp(int SRGainDisplay) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setAISR start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(33);
            request.writeString("IE");
            request.writeInt(SRGainDisplay);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int getPowerStatusImp() {
        int ret;
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "getPowerStatus start ");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(37);
            request.writeString("E");
            int ret2 = this.VSObject.invoke(request, reply);
            if (ret2 == 0) {
                Log.i(TAG, "getPowerStatus : success");
                ret = reply.readInt();
            } else {
                Log.i(TAG, "getPowerStatus  : failed");
                ret = 61135;
            }
            Log.i(TAG, "getPowerStatus : Status: (" + Integer.toHexString(ret) + ")");
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setParametersImp(String strCommand) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(36);
            request.writeString("SE");
            request.writeString(strCommand);
            Log.i(TAG, "setParamters -> do invoke w/ command is [" + strCommand + "]");
            String BBK_PRODUCT_MODEL = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
            Log.i(TAG, "Get BBK_PRODUCT_MODEL (" + BBK_PRODUCT_MODEL + ") ");
            if (BBK_PRODUCT_MODEL != null && (BBK_PRODUCT_MODEL.contains("PD2304") || BBK_PRODUCT_MODEL.contains("PD2307") || BBK_PRODUCT_MODEL.contains("TD2205") || BBK_PRODUCT_MODEL.contains("PD2243") || BBK_PRODUCT_MODEL.contains("PD2243F_EX") || BBK_PRODUCT_MODEL.contains("PD2227") || BBK_PRODUCT_MODEL.contains("TD2204") || BBK_PRODUCT_MODEL.contains("PD2241") || BBK_PRODUCT_MODEL.contains("PD2242") || BBK_PRODUCT_MODEL.contains("PD2241F_EX") || BBK_PRODUCT_MODEL.contains("PD2242F_EX") || BBK_PRODUCT_MODEL.contains("PD2254") || BBK_PRODUCT_MODEL.contains("PD2266") || BBK_PRODUCT_MODEL.contains("PD2266F_EX") || BBK_PRODUCT_MODEL.contains("PD2309") || BBK_PRODUCT_MODEL.contains("PD2309F_EX") || BBK_PRODUCT_MODEL.contains("PD2359") || BBK_PRODUCT_MODEL.contains("PD2359F_EX") || BBK_PRODUCT_MODEL.contains("PD2403") || BBK_PRODUCT_MODEL.contains("PD2417") || BBK_PRODUCT_MODEL.contains("PD2408") || BBK_PRODUCT_MODEL.contains("PD2425") || BBK_PRODUCT_MODEL.contains("PD2426") || BBK_PRODUCT_MODEL.contains("PD2426F_EX") || BBK_PRODUCT_MODEL.contains("PD2452"))) {
                Log.i(TAG, "setParamters -> skip set framework");
            }
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setPassThroughModeImp(int mode) {
        return -1;
    }

    public int setUseCaseImp(VisdisplaySetting.UsecaseInfo useCaseInfo) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            VisdisplaySetting.PrintInfo printinfo = new VisdisplaySetting.PrintInfo();
            printinfo.showUsecaseInfo(useCaseInfo);
            useCaseInfo.showUsecaseInfo();
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(2);
            request.writeString("PIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIE");
            request.writeParcelable(useCaseInfo, 0);
            if (useCaseInfo.mUsecaseID == 61099 || useCaseInfo.mUsecaseID == 61094) {
                VisdisplaySetting.FrameworkInfo frameworkInfor = new VisdisplaySetting.FrameworkInfo(0, "RepeatFrame", 0, 0, 0, VisdisplaySetting.EN_REPEAT_UI_ON, 0, 0, 0, 0, 0, 60880, VisdisplaySetting.EN_DISPLAY_MODE_GAME);
                Log.i(TAG, "setRepeat Mode (" + useCaseInfo.mUsecaseID + ")");
                this.VSObject.setFramework(frameworkInfor);
            }
            String BBK_PRODUCT_MODEL = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
            Log.i(TAG, "Get BBK_PRODUCT_MODEL (" + BBK_PRODUCT_MODEL + ") ");
            if (BBK_PRODUCT_MODEL == null || (!BBK_PRODUCT_MODEL.contains("PD2304") && !BBK_PRODUCT_MODEL.contains("PD2307") && !BBK_PRODUCT_MODEL.contains("TD2205") && !BBK_PRODUCT_MODEL.contains("PD2227") && !BBK_PRODUCT_MODEL.contains("TD2204") && !BBK_PRODUCT_MODEL.contains("PD2241") && !BBK_PRODUCT_MODEL.contains("PD2242") && !BBK_PRODUCT_MODEL.contains("PD2243") && !BBK_PRODUCT_MODEL.contains("PD2241F_EX") && !BBK_PRODUCT_MODEL.contains("PD2242F_EX") && !BBK_PRODUCT_MODEL.contains("PD2243F_EX") && !BBK_PRODUCT_MODEL.contains("PD2254") && !BBK_PRODUCT_MODEL.contains("PD2266") && !BBK_PRODUCT_MODEL.contains("PD2266F_EX") && !BBK_PRODUCT_MODEL.contains("PD2309") && !BBK_PRODUCT_MODEL.contains("PD2309F_EX") && !BBK_PRODUCT_MODEL.contains("PD2359") && !BBK_PRODUCT_MODEL.contains("PD2359F_EX") && !BBK_PRODUCT_MODEL.contains("PD2403") && !BBK_PRODUCT_MODEL.contains("PD2425") && !BBK_PRODUCT_MODEL.contains("PD2426") && !BBK_PRODUCT_MODEL.contains("PD2426F_EX") && !BBK_PRODUCT_MODEL.contains("PD2452"))) {
                Log.i(TAG, "mUsecaseInfo.mUsecaseID (" + Integer.toHexString(this.VSObject.mUsecaseInfo.mUsecaseID) + ")");
                if (this.VSObject.mUsecaseInfo.mUsecaseID == 61088 && this.VSObject.mUsecaseInfo.mUsecaseID == 61092) {
                    VisdisplaySetting.FrameworkInfo frameworkInfor2 = new VisdisplaySetting.FrameworkInfo(61088, "OSDBITOFF", 0, 0, 0, VisdisplaySetting.EN_REPEAT_UI_OFF, 0, 0, 0, 0, 0, 60880, VisdisplaySetting.EN_DISPLAY_MODE_GAME);
                    Log.i(TAG, "Exit Display2 -> send OSD BIT OFF Mode to framework new usecase ID (" + useCaseInfo.mUsecaseID + ")");
                    this.VSObject.setFramework(frameworkInfor2);
                    Log.i(TAG, "setFramework end.");
                }
            } else {
                Log.i(TAG, "setUseCase -> skip set framework");
            }
            int ret = this.VSObject.invoke(request, reply);
            this.VSObject.mUsecaseInfo = useCaseInfo;
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setNRImp(int NRMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(3);
            request.writeString("IE");
            request.writeInt(NRMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMCImp(int MEMCMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(4);
            request.writeString("IE");
            request.writeInt(MEMCMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setSDR2HDRImp(int SDR2HDRMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(6);
            request.writeString("IE");
            request.writeInt(SDR2HDRMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public VisdisplaySetting.ASICInfo getASICInfoImp() {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        VisdisplaySetting.ASICInfo para = null;
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(8);
            request.writeString("SE");
            String name = VisdisplaySetting.ASICInfo.class.getName();
            request.writeString(name);
            this.VSObject.invoke(request, reply);
            int ret = reply.readInt();
            if (ret == 0) {
                Log.i(TAG, "getASICInfo success");
                para = (VisdisplaySetting.ASICInfo) reply.readParcelable(VisdisplaySetting.ASICInfo.class.getClassLoader());
                para.showASICInfo();
            } else {
                Log.i(TAG, "getASICInfo fail");
            }
            return para;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setColorImp(VisdisplaySetting.ColorInfo ColorInfor) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(10);
            request.writeString("PIIIIIIE");
            request.writeParcelable(ColorInfor, 0);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setWhiteBalanceImp(VisdisplaySetting.WhiteBalanceInfo WhiteBalanceInfor) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(14);
            request.writeString("PIIIIIIIIE");
            request.writeParcelable(WhiteBalanceInfor, 0);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int resetHWImp() {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(19);
            request.writeString("E");
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int enableWatchdogImp(int Enable) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(22);
            request.writeString("IE");
            request.writeInt(Enable);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setSRImp(int SRMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(24);
            request.writeString("IE");
            request.writeInt(SRMode);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int getMEMCFPSImp() {
        Log.i(TAG, "HIDL did not support getMEMCFPS, return 0");
        return 0;
    }

    public int getMemcModeImp() {
        Log.i(TAG, "under Android 14, HIDL did not support getMemcMode, return 0");
        return 0;
    }

    public int getSDR2HDRModeImp() {
        Log.i(TAG, "under Android 14, HIDL did not support getSDR2HDRMode, return 0");
        return 0;
    }

    public int getPassthroughStatusImp() {
        Log.i(TAG, "under Android 14, HIDL did not support getPassthroughStatus, return 0");
        return 0;
    }

    public int setLightPlusImp(int enHdrLightPlusMode, int enSdrNitsMaxCurrent, int enHdrNitsMaxTarget, int enSdr2HdrThreshold, int enHdrThreshold) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            String strCommand = (((("HdrLightPlusMode:" + Integer.toString(enHdrLightPlusMode)) + ", SdrNitsMaxCurrent:" + Integer.toString(enSdrNitsMaxCurrent)) + ", HdrNitsMaxTarget:" + Integer.toString(enHdrNitsMaxTarget)) + ", Sdr2HdrThreshold:" + Integer.toString(enSdr2HdrThreshold)) + ", Hdr_Threshold:" + Integer.toString(enHdrThreshold);
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(41);
            request.writeString("SE");
            request.writeString(strCommand);
            Log.i(TAG, "setLightPlusImp -> do invoke w/ command is [" + strCommand + "]");
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int enableLightPlusImp(int enable) {
        Log.i(TAG, "under Android 14, HIDL did not support enableLightPlusImp, return 0");
        return 0;
    }

    public int getUsecaseIDImp() {
        int ret;
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(30);
            request.writeString("E");
            int ret2 = this.VSObject.invoke(request, reply);
            if (ret2 == 0) {
                Log.i(TAG, "getUsecaseID : success");
                ret = reply.readInt();
            } else {
                ret = 61088;
            }
            Log.i(TAG, "getUsecaseID: ID: (" + Integer.toHexString(ret) + ")");
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int getTEImp() {
        int ret;
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(43);
            request.writeString("E");
            this.VSObject.invoke(request, reply);
            int ret2 = reply.readInt();
            if (ret2 == 0) {
                Log.i(TAG, "getTE : SUCCESS");
                ret = reply.readInt();
            } else {
                ret = 0;
            }
            Log.i(TAG, "getTE : (" + ret + ")");
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setColorHueImp(int colorHue) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(32);
            request.writeString("IE");
            request.writeInt(colorHue);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMTKSprStatusImp(int SprEn) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(35);
            request.writeString("IE");
            request.writeInt(SprEn);
            int ret = this.VSObject.invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int savePTBeautyFilm_LUT(int LUT_ID, byte[] Fore_Luts_content, byte[] Back_Luts_content) {
        Log.i(TAG, "under Android 14, HIDL did not support savePTBeautyFilm_LUT, return 0");
        return 0;
    }
}
