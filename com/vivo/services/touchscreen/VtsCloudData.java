package com.vivo.services.touchscreen;

import android.content.Context;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VtsCloudData {
    private static final boolean DBG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String TAG = "VtsCloudData";
    private Context mContext;

    public VtsCloudData(Context context) {
        this.mContext = context;
    }

    private String digestSHAOfString(String src) throws NoSuchAlgorithmException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] messageDigest = md.digest(src.getBytes());
            BigInteger no = new BigInteger(1, messageDigest);
            String hashtext = no.toString(16);
            StringBuilder paddedHash = new StringBuilder(hashtext);
            while (paddedHash.length() < 32) {
                paddedHash.insert(0, "0");
            }
            return paddedHash.toString();
        } catch (Exception e) {
            VSlog.i(TAG, "Failed to digest SHA-256..");
            return "";
        }
    }

    private void zipFiles(String sourceDir, String zipFilePath) throws IOException {
        FileOutputStream fos = null;
        ZipOutputStream zos = null;
        try {
            fos = new FileOutputStream(zipFilePath);
            zos = new ZipOutputStream(fos);
            File directory = new File(sourceDir);
            zip(directory, directory, zos);
            zos.close();
            fos.close();
        } catch (Throwable th) {
            if (zos != null) {
                zos.close();
            }
            if (fos != null) {
                fos.close();
            }
            throw th;
        }
    }

    private void zip(File mainDirectory, File directory, ZipOutputStream zos) throws IOException {
        File[] files = directory.listFiles();
        byte[] buffer = new byte[1024];
        for (File file : files) {
            if (file.isDirectory()) {
                zip(mainDirectory, file, zos);
            } else {
                FileInputStream fis = new FileInputStream(file);
                ZipEntry ze = new ZipEntry(file.getPath().substring(mainDirectory.getPath().length() + 1));
                zos.putNextEntry(ze);
                while (true) {
                    try {
                        int length = fis.read(buffer);
                        if (length <= 0) {
                            break;
                        } else {
                            zos.write(buffer, 0, length);
                        }
                    } finally {
                        fis.close();
                        zos.closeEntry();
                    }
                }
            }
        }
    }

    public void VtsCloudDataSend(int moduleid, String eventId, int extype, String logpath, String fullhash) throws JSONException, NoSuchAlgorithmException {
        VtsCloudDataSend(moduleid, eventId, extype, logpath, fullhash, null, null);
    }

    /* JADX WARN: Removed duplicated region for block: B:21:0x00f9  */
    /* JADX WARN: Removed duplicated region for block: B:31:0x0182  */
    /* JADX WARN: Removed duplicated region for block: B:34:0x0193  */
    /* JADX WARN: Removed duplicated region for block: B:35:0x019c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void VtsCloudDataSend(int r20, java.lang.String r21, int r22, java.lang.String r23, java.lang.String r24, java.lang.String r25, java.lang.String r26) throws org.json.JSONException, java.security.NoSuchAlgorithmException {
        /*
            Method dump skipped, instructions count: 418
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.touchscreen.VtsCloudData.VtsCloudDataSend(int, java.lang.String, int, java.lang.String, java.lang.String, java.lang.String, java.lang.String):void");
    }
}
