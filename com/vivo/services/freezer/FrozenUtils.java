package com.vivo.services.freezer;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.HandlerThread;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class FrozenUtils {
    FrozenUtils() {
    }

    public static void close(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception e) {
            }
        }
    }

    private static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }

    protected static boolean writePath(String path, String value) throws Exception {
        PrintWriter pw = null;
        boolean result = false;
        try {
            try {
                pw = new PrintWriter(new FileOutputStream(path));
                pw.write(value);
                result = true;
            } catch (Exception e) {
                VSlog.e(FreezerManager.TAG, String.format("writeFile fail %s %s", path, e.toString()));
                if (pw != null) {
                }
            }
            closeQuietly(pw);
            return result;
        } catch (Throwable th) {
            if (pw != null) {
                closeQuietly(pw);
            }
            throw th;
        }
    }

    protected static ArrayList<String> readPath(String path, int bufferSize) throws Exception {
        BufferedReader reader = null;
        ArrayList<String> result = null;
        try {
            reader = new BufferedReader(new FileReader(path), bufferSize);
            while (true) {
                String line = reader.readLine();
                if (line == null) {
                    break;
                }
                if (result == null) {
                    result = new ArrayList<>();
                }
                result.add(line);
            }
        } catch (Exception e) {
        } catch (Throwable th) {
            closeQuietly(reader);
            throw th;
        }
        closeQuietly(reader);
        return result;
    }

    private static int[] intListToArray(List<Integer> integers) {
        int size = integers == null ? 0 : integers.size();
        if (size <= 0) {
            return null;
        }
        int[] ints = new int[size];
        for (int i = 0; i < size; i++) {
            ints[i] = integers.get(i).intValue();
        }
        return ints;
    }

    protected static int[] readPids(String path) throws Exception {
        ArrayList<String> lines = readPath(path, 128);
        int size = lines != null ? lines.size() : 0;
        if (size == 0) {
            return null;
        }
        ArrayList<Integer> pids = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            try {
                pids.add(Integer.valueOf(Integer.parseInt(lines.get(i))));
            } catch (NumberFormatException e) {
            }
        }
        return intListToArray(pids);
    }

    protected static String millisToWallTime(long millis) {
        long seconds = millis / 1000;
        StringBuilder sb = new StringBuilder();
        long days = seconds / 86400;
        if (days > 0) {
            sb.append(days).append("d");
        }
        long hours = (seconds % 86400) / 3600;
        if (hours > 0 || days > 0) {
            sb.append(hours).append("h");
        }
        long minutes = (seconds % 3600) / 60;
        if (days > 0 || hours > 0 || minutes > 0) {
            sb.append(minutes).append("m");
        }
        long sec = seconds % 60;
        sb.append(sec).append("s");
        return sb.toString();
    }

    public static ApplicationInfo getApplicationInfoAsUser(Context context, String packageName, int userId) {
        PackageManager pm = context.getPackageManager();
        if (pm == null) {
            return null;
        }
        try {
            return pm.getApplicationInfoAsUser(packageName, 0, userId);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static int getUidForPackage(Context context, String packageName) {
        return getUidForPackage(context, packageName, 0);
    }

    public static int getUidForPackage(Context context, String packageName, int userId) {
        ApplicationInfo app = getApplicationInfoAsUser(context, packageName, userId);
        if (app != null) {
            return app.uid;
        }
        return -1;
    }

    public static Looper createLooper(String name) {
        HandlerThread ht = new HandlerThread(name);
        ht.start();
        return ht.getLooper();
    }
}
