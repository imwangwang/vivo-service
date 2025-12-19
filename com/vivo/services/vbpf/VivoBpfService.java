package com.vivo.services.vbpf;

import android.content.Context;
import android.os.ServiceManager;
import com.vivo.common.utils.VLog;
import vendor.vivo.hardware.vivobpf.IVivoBpf;
import vendor.vivo.hardware.vivobpf.IVivoBpfCallback;
import vivo.app.vbpf.IVivoBpfService;

/* loaded from: classes.dex */
public class VivoBpfService extends IVivoBpfService.Stub {
    private static final String TAG = "VivoBpfService";
    private static final String VIVOBPF_AIDL_NAME = "vendor.vivo.hardware.vivobpf.IVivoBpf/default";

    public VivoBpfService(Context context) {
        try {
            IVivoBpf mIVivoBpf = IVivoBpf.Stub.asInterface(ServiceManager.checkService(VIVOBPF_AIDL_NAME));
            if (mIVivoBpf == null) {
                VLog.d(TAG, "Get IVivoBpf service failed");
            } else {
                VivoBpfCallback mIVivoBpfCallback = new VivoBpfCallback();
                mIVivoBpf.vbpfSetServerCallback(mIVivoBpfCallback, TAG);
                VLog.d(TAG, "Get IVivoBpf service success");
            }
        } catch (Exception e) {
            VLog.e(TAG, "IVivoBpf Init Exception", e);
        }
    }

    class VivoBpfCallback extends IVivoBpfCallback.Stub {
        VivoBpfCallback() {
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public int vbpfCallbackToClient(String data) {
            if (data.isEmpty()) {
                VLog.d(VivoBpfService.TAG, "Empty Message.");
                return -1;
            }
            VLog.d(VivoBpfService.TAG, "vbpfCallbackToClient:" + data);
            if ("VivoBpfService_TestMessage".equals(data)) {
                return 0;
            }
            VLog.d(VivoBpfService.TAG, "VivoBpfService receive unknown message:" + data);
            return -1;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendBpfProgToCient(String name) {
            VLog.d(VivoBpfService.TAG, "vbpfSendBpfProgToCient.");
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendProgNamesToClient() {
            VLog.d(VivoBpfService.TAG, "vbpfSendProgNamesToClient.");
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendConfigToClient() {
            VLog.d(VivoBpfService.TAG, "vbpfSendConfigToClient.");
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public int getInterfaceVersion() {
            return 1;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public String getInterfaceHash() {
            return "44736d6ee1fe2649649f6ca67e0b71c93a52f5ce";
        }
    }
}
