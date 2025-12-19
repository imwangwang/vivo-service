package com.vivo.services.securitydetect;

import com.android.server.pm.permission.VivoPermissionImpl;
import com.android.server.policy.InputExceptionReport;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Map;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DetectUtils {
    private static final String TAG = "DetectUtils";
    private static final String[] strHex = {"0", "1", "2", "3", "4", InputExceptionReport.LEVEL_VERY_LOW, "6", "7", "8", "9", "a", "b", "c", "d", "e", "f"};

    public static String getFileHashFromInputStream(FileInputStream fis) throws IOException {
        int i;
        try {
            try {
                MessageDigest messageDigest = MessageDigest.getInstance(VivoPermissionImpl.VivoPermissionImplReceiver.SHA1);
                byte[] buffer = new byte[4096];
                while (true) {
                    int len = fis.read(buffer);
                    if (len <= 0) {
                        break;
                    }
                    messageDigest.update(buffer, 0, len);
                }
                byte[] digest = messageDigest.digest();
                StringBuilder sb = new StringBuilder();
                for (int b : digest) {
                    int d = b;
                    if (d < 0) {
                        d += 256;
                    }
                    int d1 = d / 16;
                    int d2 = d % 16;
                    sb.append(strHex[d1]).append(strHex[d2]);
                }
                return sb.toString();
            } finally {
                if (fis != null) {
                    try {
                        fis.close();
                    } catch (IOException e) {
                        VSlog.e(TAG, "getFileSha1FromInputStream IOException " + e.fillInStackTrace());
                    }
                }
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "getFileSha1FromInputStream fail " + e2.fillInStackTrace());
            if (fis != null) {
                try {
                    fis.close();
                    return null;
                } catch (IOException e3) {
                    VSlog.e(TAG, "getFileSha1FromInputStream IOException " + e3.fillInStackTrace());
                    return null;
                }
            }
            return null;
        }
    }

    public static String createSubExtInfo(Map extraInfoMap) {
        if (extraInfoMap != null && extraInfoMap.size() > 0) {
            JSONObject jo = new JSONObject(extraInfoMap);
            return jo.toString();
        }
        return "";
    }
}
