package com.android.server.servicecheck;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CertificateCheckWhenYes {
    static final String TAG = "VivoSecureCheckServiceImpl";

    public static boolean startCertificateCheck(HashMap<String, String> certificateDate) throws IOException {
        StringBuilder sb;
        VSlog.d(TAG, "startCertificateCheck");
        String EAStatus = "";
        FileInputStream is = null;
        boolean needNotify = true;
        try {
            try {
                FileInputStream is2 = new FileInputStream("/sys/firmware/devicetree/base/chosen/EAStatus");
                byte[] buffer = new byte[4096];
                int count = is2.read(buffer);
                if (count > 0) {
                    EAStatus = new String(buffer, 0, count - 1);
                    VSlog.e(TAG, "startCertificateCheck EAStatus = " + EAStatus);
                }
                if ("0".equals(EAStatus)) {
                    needNotify = false;
                    certificateDate.put("certificatet_result", EAStatus);
                    certificateDate.put("certificatet_reason", "success");
                } else {
                    certificateDate.put("certificatet_result", EAStatus);
                    certificateDate.put("certificatet_reason", "abnormal");
                }
                try {
                    is2.close();
                } catch (IOException e) {
                    e = e;
                    sb = new StringBuilder();
                    VSlog.d(TAG, sb.append("is.close failed exception= ").append(e).toString());
                    return needNotify;
                }
            } catch (Exception e2) {
                certificateDate.put("certificatet_result", "null");
                certificateDate.put("certificatet_reason", e2.toString());
                VSlog.e(TAG, "No /sys/firmware/devicetree/base/chosen/deviceid exception= " + e2);
                if (0 != 0) {
                    try {
                        is.close();
                    } catch (IOException e3) {
                        e = e3;
                        sb = new StringBuilder();
                        VSlog.d(TAG, sb.append("is.close failed exception= ").append(e).toString());
                        return needNotify;
                    }
                }
            }
            return needNotify;
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    is.close();
                } catch (IOException e4) {
                    VSlog.d(TAG, "is.close failed exception= " + e4);
                }
            }
            throw th;
        }
    }
}
