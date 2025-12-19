package com.android.server.usb;

import android.content.Intent;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbPortStatus;
import android.os.FtBuild;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUsbVcodeReport {
    public static final int CLICK_USB_FUNCTION_CANCLE = 4;
    public static final int CLICK_USB_FUNCTION_CAR_WORKNET = 6;
    public static final int CLICK_USB_FUNCTION_MTP = 3;
    public static final int CLICK_USB_FUNCTION_NONE = 1;
    public static final int CLICK_USB_FUNCTION_OUTSIDE = 5;
    public static final int CLICK_USB_FUNCTION_PTP = 2;
    private static final String EVENT_ID_DEVICE_INFO = "N681|10002";
    private static final String EVENT_ID_OPERATE_INFO = "N681|10001";
    private static final String MODULE_ID = "N681";
    private static final int REPORT_USB_FUNCTION_CAR = 4;
    private static final int REPORT_USB_FUNCTION_MTP = 3;
    private static final int REPORT_USB_FUNCTION_NONE = 1;
    private static final int REPORT_USB_FUNCTION_PTP = 2;
    private static final String TAG = "VivoUsbVcodeReport";
    private long mDeviceAttachTime;
    private long mHostAttachTime;
    private int mClickType = 5;
    private int mReportUsbFunction = 0;

    public void reportOperateInfo(int type, int click, int function) {
        if (FtBuild.isOverSeas()) {
            return;
        }
        Map params = new HashMap();
        params.put("type", String.valueOf(type));
        params.put("click", String.valueOf(click));
        params.put("function", String.valueOf(function));
        VSlog.d(TAG, "params = " + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_OPERATE_INFO, System.currentTimeMillis(), 0L, params);
    }

    private void reportDeviceInfo(int type, String name, String vid, long st, long et) {
        Map params = new HashMap();
        params.put("device_name", name);
        params.put("pid_vid", vid);
        params.put("device_type", String.valueOf(type));
        params.put(DataReportNova.REPORT_APP_START_TIME_KEY, String.valueOf(st));
        params.put(DataReportNova.REPORT_APP_END_TIME_KEY, String.valueOf(et));
        VSlog.d(TAG, "params = " + params);
        EventTransfer.getInstance().singleEvent(MODULE_ID, EVENT_ID_DEVICE_INFO, System.currentTimeMillis(), 0L, params);
    }

    public void updateHostStatus(Intent intent, boolean isUsbDeviceAttached) {
        long nowTime = System.currentTimeMillis();
        if (isUsbDeviceAttached) {
            this.mHostAttachTime = nowTime;
            return;
        }
        UsbDevice device = (UsbDevice) intent.getParcelableExtra(VivoMultiLandsConstants.WINDOWS_RATIO_DEVICE);
        if (device != null) {
            String name = device.getProductName();
            int vid = device.getVendorId();
            reportDeviceInfo(1, name, "" + vid, this.mHostAttachTime, nowTime);
        }
    }

    public void updatePortStatus(UsbPortStatus status) {
        long nowTime = System.currentTimeMillis();
        if (!status.isConnected()) {
            reportDeviceInfo(2, "-1", null, this.mDeviceAttachTime, nowTime);
        } else {
            this.mDeviceAttachTime = nowTime;
        }
    }

    public void onClickItem(int which, int checked) {
        switch (which) {
            case 1:
                this.mClickType = 1;
                this.mReportUsbFunction = 1;
                break;
            case 2:
                this.mClickType = 2;
                this.mReportUsbFunction = 2;
                break;
            case 3:
                this.mClickType = 3;
                this.mReportUsbFunction = 3;
                break;
            case 4:
                this.mClickType = 4;
                this.mReportUsbFunction = checked + 1;
                break;
            case 6:
                this.mClickType = 6;
                this.mReportUsbFunction = 4;
                break;
        }
    }

    public void onDialogDismiss(int checked, int outTpye) {
        if (this.mClickType == 5) {
            this.mReportUsbFunction = checked + 1;
        }
        reportOperateInfo(outTpye, this.mClickType, this.mReportUsbFunction);
        this.mClickType = 5;
    }
}
