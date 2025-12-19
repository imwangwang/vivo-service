package com.vivo.services.vpivot.utils;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/* loaded from: classes.dex */
public class PivotFile {
    public static boolean writeFile(String filePath, String content) {
        File file = new File(filePath);
        try {
            FileWriter mFileWriter = new FileWriter(file, false);
            mFileWriter.write(content);
            mFileWriter.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean writeFileCreate(String filePath, String content) throws IOException {
        File file = new File(filePath);
        File dir = new File(file.getParent());
        if (!dir.exists()) {
            dir.mkdirs();
        }
        try {
            if (!file.exists()) {
                file.createNewFile();
            } else {
                file.delete();
                file.createNewFile();
            }
            FileWriter mFileWriter = new FileWriter(file, false);
            mFileWriter.write(content);
            mFileWriter.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static String readFile(String filePath) {
        String res = "";
        File file = new File(filePath);
        if (!file.exists()) {
            return "";
        }
        try {
            char[] buf = new char[1024];
            FileReader fileReader = new FileReader(file);
            while (true) {
                int count = fileReader.read(buf);
                if (count > 0) {
                    res = res + new String(buf, 0, count);
                } else {
                    fileReader.close();
                    return res;
                }
            }
        } catch (IOException e) {
            return "";
        }
    }
}
