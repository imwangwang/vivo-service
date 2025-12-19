package com.vivo.services.rms;

import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import libcore.io.IoUtils;

/* loaded from: classes.dex */
public class SysFsModifier {
    private static final String TAG = "SysFsModifier";
    private static final HashMap<String, String> RESTOREMAP = new HashMap<>();
    private static final byte[] BUFFER = new byte[128];
    private static final Object LOCK = new Object();

    public static boolean modify(ArrayList<String> fileNames, ArrayList<String> values) {
        synchronized (LOCK) {
            if (fileNames == null || values == null) {
                return false;
            }
            int size = fileNames.size();
            if (values.size() == size && size > 0) {
                for (int i = 0; i < size; i++) {
                    if (!modifyLocked(fileNames.get(i), values.get(i))) {
                        return false;
                    }
                }
                return true;
            }
            return false;
        }
    }

    public static boolean modifyLocked(String fileName, String value) {
        String oldValue;
        if (fileName == null || value == null) {
            return false;
        }
        File file = new File(fileName);
        if (file.exists() && (oldValue = readSysFs(file)) != null) {
            if (oldValue.equals(value)) {
                return true;
            }
            if (writeSysFs(file, value)) {
                if (!RESTOREMAP.containsKey(fileName)) {
                    RESTOREMAP.put(fileName, oldValue);
                }
                return true;
            }
        }
        return false;
    }

    public static void restore(ArrayList<String> fileNames) {
        synchronized (LOCK) {
            ArrayList<String> removes = new ArrayList<>();
            Iterator<String> it = fileNames.iterator();
            while (it.hasNext()) {
                String fileName = it.next();
                if (RESTOREMAP.containsKey(fileName)) {
                    File file = new File(fileName);
                    if (file.exists() && writeSysFs(file, RESTOREMAP.get(fileName))) {
                        removes.add(fileName);
                    }
                }
            }
            Iterator<String> it2 = removes.iterator();
            while (it2.hasNext()) {
                String key = it2.next();
                RESTOREMAP.remove(key);
            }
        }
    }

    public static void restore() {
        synchronized (LOCK) {
            ArrayList<String> removes = new ArrayList<>();
            for (String fileName : RESTOREMAP.keySet()) {
                File file = new File(fileName);
                if (file.exists() && writeSysFs(file, RESTOREMAP.get(fileName))) {
                    removes.add(fileName);
                }
            }
            Iterator<String> it = removes.iterator();
            while (it.hasNext()) {
                String key = it.next();
                RESTOREMAP.remove(key);
            }
            if (!RESTOREMAP.isEmpty()) {
                for (String fileName2 : RESTOREMAP.keySet()) {
                    VLog.e(TAG, String.format("restore fail  %s %s", fileName2, RESTOREMAP.get(fileName2)));
                }
            }
        }
    }

    public static String readSysFs(File file) {
        FileInputStream in = null;
        String result = null;
        try {
            try {
                in = new FileInputStream(file);
                int len = in.read(BUFFER);
                if (len > 0) {
                    result = new String(BUFFER, 0, len);
                }
            } catch (Exception e) {
                VLog.e(TAG, String.format("readSysFs fail %s %s", file.getName(), e.toString()));
            }
            return result;
        } finally {
            IoUtils.closeQuietly(in);
        }
    }

    public static boolean writeSysFs(File file, String value) {
        PrintWriter pw = null;
        boolean result = false;
        try {
            try {
                pw = new PrintWriter(new FileOutputStream(file));
                pw.write(value);
                result = true;
            } catch (Exception e) {
                VLog.e(TAG, String.format("writeSysFs fail %s %s", file.getName(), e.toString()));
                if (pw != null) {
                }
            }
            pw.close();
            return result;
        } catch (Throwable th) {
            if (pw != null) {
                pw.close();
            }
            throw th;
        }
    }
}
