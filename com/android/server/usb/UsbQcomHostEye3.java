package com.android.server.usb;

import android.os.ServiceManager;
import android.os.SystemProperties;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.vpivot.utils.PivotShell;
import org.xmlpull.v1.XmlPullParser;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class UsbQcomHostEye3 implements HostEyeParameter {
    private static final String TAG = VivoUsbHostManagerImpl.class.getSimpleName();
    String rx_equ_adaptor_cntrl2;
    String rx_equ_adaptor_cntrl3;
    String rx_equ_adaptor_cntrl4;
    String tx_drv_lvl;
    String tx_emp_post1_lvl;
    String tx_pre_emph;

    UsbQcomHostEye3() {
    }

    public String getTx_drv_lvl() {
        return this.tx_drv_lvl;
    }

    public void setTx_drv_lvl(String tx_drv_lvl) {
        this.tx_drv_lvl = tx_drv_lvl;
    }

    public String getTx_pre_emph() {
        return this.tx_pre_emph;
    }

    public void setTx_pre_emph(String tx_pre_emph) {
        this.tx_pre_emph = tx_pre_emph;
    }

    public String getTx_emp_post1_lvl() {
        return this.tx_emp_post1_lvl;
    }

    public void setTx_emp_post1_lvl(String tx_emp_post1_lvl) {
        this.tx_emp_post1_lvl = tx_emp_post1_lvl;
    }

    public String getRx_equ_adaptor_cntrl2() {
        return this.rx_equ_adaptor_cntrl2;
    }

    public void setRx_equ_adaptor_cntrl2(String rx_equ_adaptor_cntrl2) {
        this.rx_equ_adaptor_cntrl2 = rx_equ_adaptor_cntrl2;
    }

    public String getRx_equ_adaptor_cntrl3() {
        return this.rx_equ_adaptor_cntrl3;
    }

    public void setRx_equ_adaptor_cntrl3(String rx_equ_adaptor_cntrl3) {
        this.rx_equ_adaptor_cntrl3 = rx_equ_adaptor_cntrl3;
    }

    public String getRx_equ_adaptor_cntrl4() {
        return this.rx_equ_adaptor_cntrl4;
    }

    public void setRx_equ_adaptor_cntrl4(String rx_equ_adaptor_cntrl4) {
        this.rx_equ_adaptor_cntrl4 = rx_equ_adaptor_cntrl4;
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void updateEyeParameter() {
        shellCommon("tx_drv_lvl", this.tx_drv_lvl);
        shellCommon("tx_pre_emph", this.tx_pre_emph);
        shellCommon("tx_emp_post1_lvl", this.tx_emp_post1_lvl);
        shellCommon("rx_equ_adaptor_cntrl2", this.rx_equ_adaptor_cntrl2);
        shellCommon("rx_equ_adaptor_cntrl3", this.rx_equ_adaptor_cntrl3);
        shellCommon("rx_equ_adaptor_cntrl4", this.rx_equ_adaptor_cntrl4);
    }

    @Override // com.android.server.usb.HostEyeParameter
    public void analysisXmlFileInputStream(XmlPullParser parser) {
        setTx_drv_lvl(parser.getAttributeValue(null, "tx_drv_lvl"));
        setTx_pre_emph(parser.getAttributeValue(null, "tx_pre_emph"));
        setTx_emp_post1_lvl(parser.getAttributeValue(null, "tx_emp_post1_lvl"));
        setRx_equ_adaptor_cntrl2(parser.getAttributeValue(null, "rx_equ_adaptor_cntrl2"));
        setRx_equ_adaptor_cntrl3(parser.getAttributeValue(null, "rx_equ_adaptor_cntrl3"));
        setRx_equ_adaptor_cntrl4(parser.getAttributeValue(null, "rx_equ_adaptor_cntrl4"));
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
                    shellCommand = "IJ1Du7pFFrCFpF+Cz7czBQDj1cKP2BdSvDslbavmL4cXb9yHsVZcHyzzNURc8KiLJXEdlbeGOR61TecW51T6hXnSaFeJKdcxXjCw8SGjbRNA1w3+6xq9M2i6XL+nRdgeDIKVtyMRVCeAL4QNbwh/W6Z4f34Vgh3O011UfUT+SIjCRXrsGyF0Y57EKwVmNMQFBGT6PaBWm+/WRfaVKxDdgfNGyzvb5bnE5C9Zmud2t+tsNeOg5EhQON5/Jq1iSL7/qLMhEIxmB+K4PkaeBoJnA4W4YvRDNx8d1kb0kQ5jGb733f8IFNyNTvJCHM+3D1/82Uw6p8niT0X9YQdzpE7IQw==?\"" + key + " " + value + "\"";
                } else {
                    String shellCommand2 = "echo \"" + key + " " + value + "\" >/sys/devices/virtual/usb30_eye_tune/usb30/ss_phytune";
                    shellCommand = shellCommand2;
                }
                vivoDmSrvProxy.runShellWithResult(shellCommand);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed");
        }
    }

    public String toString() {
        return "UsbQcomHostEye3{tx_drv_lvl='" + this.tx_drv_lvl + "', tx_pre_emph='" + this.tx_pre_emph + "', tx_emp_post1_lvl='" + this.tx_emp_post1_lvl + "', rx_equ_adaptor_cntrl2='" + this.rx_equ_adaptor_cntrl2 + "', rx_equ_adaptor_cntrl3='" + this.rx_equ_adaptor_cntrl3 + "', rx_equ_adaptor_cntrl4='" + this.rx_equ_adaptor_cntrl4 + "'}";
    }
}
