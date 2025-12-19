package com.android.server.usb;

import android.os.ServiceManager;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.vpivot.utils.PivotShell;
import org.xmlpull.v1.XmlPullParser;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class UsbQcomEusbHostEye2 implements HostEyeParameter {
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

    UsbQcomEusbHostEye2() {
    }

    public String getReg1() {
        return this.reg1;
    }

    public void setReg1(String reg1) {
        this.reg1 = reg1;
    }

    public String getVal1() {
        return this.val1;
    }

    public void setVal1(String val1) {
        this.val1 = val1;
    }

    public String getReg2() {
        return this.reg2;
    }

    public void setReg2(String reg2) {
        this.reg2 = reg2;
    }

    public String getVal2() {
        return this.val2;
    }

    public void setVal2(String val2) {
        this.val2 = val2;
    }

    public String getReg3() {
        return this.reg3;
    }

    public void setReg3(String reg3) {
        this.reg3 = reg3;
    }

    public String getVal3() {
        return this.val3;
    }

    public void setVal3(String val3) {
        this.val3 = val3;
    }

    public String getReg4() {
        return this.reg4;
    }

    public void setReg4(String reg4) {
        this.reg4 = reg4;
    }

    public String getVal4() {
        return this.val4;
    }

    public void setVal4(String val4) {
        this.val4 = val4;
    }

    public String getReg5() {
        return this.reg5;
    }

    public void setReg5(String reg5) {
        this.reg5 = reg5;
    }

    public String getVal5() {
        return this.val5;
    }

    public void setVal5(String val5) {
        this.val5 = val5;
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

    @Override // com.android.server.usb.HostEyeParameter
    public void updateEyeParameter() {
        shellCommon(this.reg1, this.val1);
        shellCommon(this.reg2, this.val2);
        shellCommon(this.reg3, this.val3);
        shellCommon(this.reg4, this.val4);
        shellCommon(this.reg5, this.val5);
    }

    private void shellCommon(String key, String value) {
        String shellCommand;
        if (TextUtils.isEmpty(key) || TextUtils.isEmpty(value)) {
            return;
        }
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    shellCommand = "YMFDzEHVSLFbn8z7Pr16pDRpjjtAQBoxNYlMlJO1R+2or2waqbRG/ZnnMA3yJnemOFABSxHutLkyMPS+AatSfgj35N8RKO8JMhgYx/YsZH0ms+qEgoqU+Yb07cTEcvTuWXqBvPTNV9PcAQIyFC8O99OCnZB1B5mB4Ybsq2bdL8g3l7l28c07FAN+BIwvc4bVYOqfqO7aiLbPnh1aIDDYGOVpuqxWx0hxbpI8P/ivfchM/ISq8PCK3suVIipjU38SGmarfLpFcrhSilYgwGtIwx9KRYwWgNngtX10aE1Yy+zxEP8WR8oiDqjk9vzKHneSKzZepeXuEKKcGyeFVPoZ2A==?\"" + key + " " + value + "\"";
                } else {
                    String shellCommand2 = "echo \"" + key + " " + value + "\" host >/sys/devices/virtual/usb_eye_tune/usb/repeater_phytune";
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
