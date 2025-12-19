package com.vivo.services.qos.util;

import android.os.Process;
import android.text.TextUtils;
import android.util.ArrayMap;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

/* loaded from: classes.dex */
public class ProcessUtils {
    public static int SYSTEM_SERVER_PID = Process.myPid();

    public static String getCmdline(int pid) {
        if (pid > 0) {
            try {
                File file = new File(String.format(Locale.US, "proc/%s/cmdline", Integer.valueOf(pid)));
                if (file.exists()) {
                    String comm = FileUtils.readKernelNode(file.getPath());
                    if (TextUtils.isEmpty(comm)) {
                        return null;
                    }
                    return comm.trim();
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public static String getCommString(int pid) {
        if (pid > 0) {
            try {
                File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(pid)));
                if (file.exists()) {
                    String comm = FileUtils.readKernelNode(file.getPath());
                    if (TextUtils.isEmpty(comm)) {
                        return null;
                    }
                    return comm.trim();
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public static int getPidForQoSProcess(String prefix, String postfix, boolean fullMatch) {
        int[] allPid;
        if (TextUtils.isEmpty(prefix) || (allPid = Process.getPids("/proc", new int[1024])) == null) {
            return -1;
        }
        for (int pid : allPid) {
            if (pid > 0) {
                String cmdline = getCmdline(pid);
                if (TextUtils.isEmpty(cmdline)) {
                    continue;
                } else if (fullMatch) {
                    if (cmdline.equals(prefix)) {
                        return pid;
                    }
                } else if (!cmdline.startsWith(prefix)) {
                    continue;
                } else {
                    if (TextUtils.isEmpty(postfix)) {
                        return pid;
                    }
                    if (cmdline.endsWith(postfix)) {
                        return pid;
                    }
                }
            }
        }
        return -1;
    }

    public static int getPidForComm(String name) {
        int[] allPid;
        String comm;
        if (TextUtils.isEmpty(name) || (allPid = Process.getPids("/proc", new int[1024])) == null) {
            return -1;
        }
        for (int pid : allPid) {
            if (pid > 0) {
                try {
                    File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(pid)));
                    if (file.exists() && (comm = FileUtils.readKernelNode(file.getPath())) != null && TextUtils.equals(name, comm.trim())) {
                        return pid;
                    }
                } catch (Exception e) {
                }
            }
        }
        return -1;
    }

    public static int getTidForComm(int pid, String threadName) {
        if (pid <= 0 || TextUtils.isEmpty(threadName)) {
            return -1;
        }
        return getComm(String.format(Locale.US, "/proc/%s/task", Integer.valueOf(pid)), threadName);
    }

    public static ArrayList<Integer> getAllTidForSameName(int pid, String threadName) {
        String comm;
        ArrayList<Integer> threads = new ArrayList<>();
        if (pid <= 0 || TextUtils.isEmpty(threadName)) {
            return threads;
        }
        int[] values = Process.getPids(String.format(Locale.US, "proc/%s/task", Integer.valueOf(pid)), new int[1024]);
        if (values == null) {
            return threads;
        }
        for (int value : values) {
            if (value > 0) {
                try {
                    File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(value)));
                    if (file.exists() && (comm = FileUtils.readKernelNode(file.getPath())) != null && TextUtils.equals(threadName, comm.trim())) {
                        threads.add(Integer.valueOf(value));
                    }
                } catch (Exception e) {
                }
            }
        }
        return threads;
    }

    public static ArrayMap<String, Integer> getTidListForThread(int pid, ArrayList<String> threadName) {
        String comm;
        ArrayMap<String, Integer> threads = new ArrayMap<>();
        if (pid <= 0 || threadName == null || threadName.isEmpty()) {
            return threads;
        }
        int[] values = Process.getPids(String.format(Locale.US, "proc/%s/task", Integer.valueOf(pid)), new int[1024]);
        if (values == null) {
            return threads;
        }
        for (int value : values) {
            if (value > 0) {
                try {
                    File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(value)));
                    if (file.exists() && (comm = FileUtils.readKernelNode(file.getPath())) != null && threadName.contains(comm.trim())) {
                        threads.put(comm, Integer.valueOf(value));
                    }
                } catch (Exception e) {
                }
            }
        }
        return threads;
    }

    public static ArrayList<Integer> getAllTidInProcess(int pid) {
        if (pid <= 0) {
            return null;
        }
        int[] values = Process.getPids(String.format(Locale.US, "proc/%s/task", Integer.valueOf(pid)), new int[1024]);
        if (values == null) {
            return null;
        }
        ArrayList<Integer> threads = new ArrayList<>();
        for (int i = 0; i < values.length && values[i] >= 0; i++) {
            threads.add(Integer.valueOf(values[i]));
        }
        return threads;
    }

    private static int getComm(String path, String name) {
        int[] values;
        String comm;
        if (TextUtils.isEmpty(path) || TextUtils.isEmpty(name) || (values = Process.getPids(path, new int[1024])) == null) {
            return -1;
        }
        for (int value : values) {
            if (value > 0) {
                try {
                    File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(value)));
                    if (file.exists() && (comm = FileUtils.readKernelNode(file.getPath())) != null && TextUtils.equals(name, comm.trim())) {
                        return value;
                    }
                } catch (Exception e) {
                }
            }
        }
        return -1;
    }

    public static String getComm(int pid) {
        if (pid > 0) {
            try {
                File file = new File(String.format(Locale.US, "proc/%s/comm", Integer.valueOf(pid)));
                if (file.exists()) {
                    String comm = FileUtils.readKernelNode(file.getPath());
                    if (TextUtils.isEmpty(comm)) {
                        return null;
                    }
                    return comm.trim();
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
