package com.android.server.usb;

import android.os.ServiceManager;
import android.os.SystemProperties;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.vpivot.utils.PivotShell;
import org.xmlpull.v1.XmlPullParser;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class UsbMtkHostEye3 implements HostEyeParameter {
    private static final String TAG = VivoUsbHostManagerImpl.class.getSimpleName();
    String reg1;
    String reg2;
    String reg3;
    String reg4;
    String reg5;
    String val1;
    String val2;
    String val3;
    String val4;
    String val5;

    UsbMtkHostEye3() {
    }

    public void setReg1(String reg1) {
        this.reg1 = reg1;
    }

    public void setVal1(String val1) {
        this.val1 = val1;
    }

    public void setReg2(String reg2) {
        this.reg2 = reg2;
    }

    public void setVal2(String val2) {
        this.val2 = val2;
    }

    public void setReg3(String reg3) {
        this.reg3 = reg3;
    }

    public void setVal3(String val3) {
        this.val3 = val3;
    }

    public void setReg4(String reg4) {
        this.reg4 = reg4;
    }

    public void setVal4(String val4) {
        this.val4 = val4;
    }

    public void setReg5(String reg5) {
        this.reg5 = reg5;
    }

    public void setVal5(String val5) {
        this.val5 = val5;
    }

    public String getReg1() {
        return this.reg1;
    }

    public String getVal1() {
        return this.val1;
    }

    public String getReg2() {
        return this.reg2;
    }

    public String getVal2() {
        return this.val2;
    }

    public String getReg3() {
        return this.reg3;
    }

    public String getVal3() {
        return this.val3;
    }

    public String getReg4() {
        return this.reg3;
    }

    public String getVal4() {
        return this.val3;
    }

    public String getReg5() {
        return this.reg3;
    }

    public String getVal5() {
        return this.val3;
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void updateEyeParameter() {
        shellCommon(this.val1, this.reg1);
        shellCommon(this.val2, this.reg2);
        shellCommon(this.val3, this.reg3);
        shellCommon(this.val4, this.reg4);
        shellCommon(this.val5, this.reg5);
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void analysisXmlFileInputStream(XmlPullParser parser) {
        setReg1(parser.getAttributeValue(null, "reg1"));
        setVal1(parser.getAttributeValue(null, "val1"));
        setReg2(parser.getAttributeValue(null, "reg2"));
        setVal2(parser.getAttributeValue(null, "val2"));
        setReg3(parser.getAttributeValue(null, "reg3"));
        setVal3(parser.getAttributeValue(null, "val3"));
        setReg4(parser.getAttributeValue(null, "reg4"));
        setVal4(parser.getAttributeValue(null, "val4"));
        setReg5(parser.getAttributeValue(null, "reg5"));
        setVal5(parser.getAttributeValue(null, "val5"));
    }

    private void shellCommon(String key, String value) {
        String shellCommand;
        if (key == null || value == null) {
            return;
        }
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    shellCommand = "jmJeYPpOgeLz3IDpLwfBETqZ6X5E2iIMLAXNoo7ucjN3D5uKK/zzR/e6fnqv3SSELFhnDKDFnfHtKsuUbf3s005ifOgOKATNYjWchPbGMlCMzrUg0EHhIlCggNevfUbhjFCG+dIuuVRuulwo/II0R5VuKJcUS2X6RZmdTXN2dXf55cg3+z/Zd8W/zmT2qAnUEauSZO+ktEHXb4301gCKzbMd9SwIg2rXistLxrOTZ2/DmSYWz8kjraiERl0UmvtJcGC3o74Umbio1GOfPc4D9oWRnrOJJuce72PuKbsIa6atn8gBQ54Iag2hHbholYu1dHIp46bvwbp60mSfUL0jqQ==?\"" + key + " " + value + "\"";
                } else {
                    String shellCommand2 = "echo \" " + value + "\" >/proc/mtk_usb/usb-phy0/u3_phy/" + key;
                    shellCommand = shellCommand2;
                }
                vivoDmSrvProxy.runShellWithResult(shellCommand);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed");
        }
    }

    public String toString() {
        String result = "reg1 =" + this.reg1 + "val1 =" + this.val1 + "reg2 =" + this.reg2 + "val2 =" + this.val2 + "reg3 =" + this.reg3 + "val3 =" + this.val3;
        return result;
    }
}
