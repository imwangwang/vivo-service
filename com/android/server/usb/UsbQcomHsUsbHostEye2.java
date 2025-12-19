package com.android.server.usb;

import android.os.ServiceManager;
import android.os.SystemProperties;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.vpivot.utils.PivotShell;
import org.xmlpull.v1.XmlPullParser;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class UsbQcomHsUsbHostEye2 implements HostEyeParameter {
    private static final String TAG = VivoUsbHostManagerImpl.class.getSimpleName();
    String param_ovrd0;
    String param_ovrd1;
    String param_ovrd2;
    String param_ovrd3;
    String param_ovrd4;
    String param_ovrd5;

    UsbQcomHsUsbHostEye2() {
    }

    public String getParam_ovrd0() {
        return this.param_ovrd0;
    }

    public void setParam_ovrd0(String param_ovrd0) {
        this.param_ovrd0 = param_ovrd0;
    }

    public String getParam_ovrd1() {
        return this.param_ovrd1;
    }

    public void setParam_ovrd1(String param_ovrd1) {
        this.param_ovrd1 = param_ovrd1;
    }

    public String getParam_ovrd2() {
        return this.param_ovrd2;
    }

    public void setParam_ovrd2(String param_ovrd2) {
        this.param_ovrd2 = param_ovrd2;
    }

    public String getParam_ovrd3() {
        return this.param_ovrd3;
    }

    public void setParam_ovrd3(String param_ovrd3) {
        this.param_ovrd3 = param_ovrd3;
    }

    public String getParam_ovrd4() {
        return this.param_ovrd4;
    }

    public void setParam_ovrd4(String param_ovrd4) {
        this.param_ovrd4 = param_ovrd4;
    }

    public String getParam_ovrd5() {
        return this.param_ovrd5;
    }

    public void setParam_ovrd5(String param_ovrd5) {
        this.param_ovrd5 = param_ovrd5;
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void updateEyeParameter() {
        shellCommon("param_ovrd0", this.param_ovrd0);
        shellCommon("param_ovrd1", this.param_ovrd1);
        shellCommon("param_ovrd2", this.param_ovrd2);
        shellCommon("param_ovrd3", this.param_ovrd3);
        shellCommon("param_ovrd4", this.param_ovrd4);
        shellCommon("param_ovrd5", this.param_ovrd5);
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
                    shellCommand = "VK8W8DslgFpo2Ir8Cb/UYHqbCtJ6BGklXQU/Xgo0Ckf64IahjKH0oaP7o/OYEm0pr7Zk6P18tUabbsNUDXlqmMO3E2IRrBHCX/jMkUAbCYUl6ml/Btyk41BmvxEAXxf7Oq0DGwRaf5a0oYB1ZcdZ7wSfypWcy0dpe+gGZG7QB+p5buwaVWR4BBghN6fyEZER7k632EJZTDbdNJ4t5RZLEGwJg5152viMOrhAYKzi+bYpQ8VpYj3AVHmXPvyDa4xtmmk0h4ZSTtXP6FV7124BfOZqH4Cmx6IJkIJLoN/o80RkUhHrH73NQdfWM43Sp3yItgykKg9tGGPnlQmTPBIytg==?\"" + key + " " + value + "\"";
                } else {
                    String shellCommand2 = "echo \"" + key + " " + value + "\" >/sys/devices/virtual/usb_eye_tune/usb/hs_phytune";
                    shellCommand = shellCommand2;
                }
                vivoDmSrvProxy.runShellWithResult(shellCommand);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed");
        }
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void analysisXmlFileInputStream(XmlPullParser parser) {
        setParam_ovrd0(parser.getAttributeValue(null, "param_ovrd0"));
        setParam_ovrd1(parser.getAttributeValue(null, "param_ovrd1"));
        setParam_ovrd2(parser.getAttributeValue(null, "param_ovrd2"));
        setParam_ovrd3(parser.getAttributeValue(null, "param_ovrd3"));
        setParam_ovrd4(parser.getAttributeValue(null, "param_ovrd4"));
        setParam_ovrd5(parser.getAttributeValue(null, "param_ovrd5"));
    }

    public String toString() {
        return "UsbQcomEusb2{param_ovrd0='" + this.param_ovrd0 + "', param_ovrd1='" + this.param_ovrd1 + "', param_ovrd2='" + this.param_ovrd2 + "', param_ovrd3='" + this.param_ovrd3 + "', param_ovrd4='" + this.param_ovrd4 + "', param_ovrd5='" + this.param_ovrd5 + "'}";
    }
}
