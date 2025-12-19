package com.vivo.services.vboost.utils;

import android.text.TextUtils;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VBoostFileUtils {
    private static final String TAG = "VBoost[VBoostFileUtils]";

    public static void writeNode(String path, String content) {
        if (TextUtils.isEmpty(path) || TextUtils.isEmpty(content)) {
            return;
        }
        FileWriter fileWriter = null;
        try {
            try {
                try {
                    fileWriter = new FileWriter(path);
                    fileWriter.write(content);
                    fileWriter.flush();
                    fileWriter.close();
                } catch (Exception e) {
                    VSlog.e(TAG, "writeNode failed!!!", e);
                    if (fileWriter == null) {
                    } else {
                        fileWriter.close();
                    }
                }
            } catch (Throwable th) {
                if (fileWriter != null) {
                    try {
                        fileWriter.close();
                    } catch (Exception e2) {
                        VSlog.e(TAG, "writeNode failed!!!", e2);
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
            VSlog.e(TAG, "writeNode failed!!!", e3);
        }
    }

    public static String readLine(File file) throws IOException {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(file));
            try {
                String line = reader.readLine();
                reader.close();
                return line;
            } finally {
            }
        } catch (Exception e) {
            VSlog.e(TAG, "readLine failed!!!", e);
            return null;
        }
    }
}
