package com.vivo.services.vboost.utils;

import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vboost.function.lists.ThreadPriorityFunction;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileFilter;
import java.io.FileReader;
import java.io.IOException;
import java.util.Locale;
import java.util.regex.Pattern;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CpuInfoUtils {
    private static final String CPU_ALLOWED_LIST_NODE = "proc/%d/task/%d/status";
    private static final String CPU_NODE_INFO_MAX_FREQ = "sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_max_freq";
    private static final String CPU_NODE_INFO_MIN_FREQ = "sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_min_freq";
    private static final String CPU_NODE_RELATED_CPUS = "sys/devices/system/cpu/cpu%d/cpufreq/related_cpus";
    private static final String CPU_ROOT_NODE = "sys/devices/system/cpu/";
    public static final String CPU_SET_NODE_BACKGROUND = "/dev/cpuset/background/cpus";
    public static final String CPU_SET_NODE_FOREGROUND = "/dev/cpuset/foreground/cpus";
    public static final String CPU_SET_NODE_H_BACKGROUND = "/dev/cpuset/h-background/cpus";
    public static final String CPU_SET_NODE_L_BACKGROUND = "/dev/cpuset/l-background/cpus";
    public static final String CPU_SET_NODE_L_FOREGROUND = "/dev/cpuset/l-foreground/cpus";
    public static final String CPU_SET_NODE_RESTRICTED = "/dev/cpuset/restricted/cpus";
    public static final String CPU_SET_NODE_SYSTEM_BACKGROUND = "/dev/cpuset/system-background/cpus";
    public static final String CPU_SET_NODE_TOP_APP = "/dev/cpuset/top-app/cpus";
    private static final String TAG = "VBoost[CpuInfoUtils]";

    public static int getCpuNum() {
        try {
            File dir = new File(CPU_ROOT_NODE);
            File[] files = dir.listFiles(new FileFilter() { // from class: com.vivo.services.vboost.utils.CpuInfoUtils.1Filter
                @Override // java.io.FileFilter
                public boolean accept(File pathname) {
                    return Pattern.matches("cpu[0-9]", pathname.getName());
                }
            });
            if (files != null) {
                return files.length;
            }
            return -1;
        } catch (Exception e) {
            VSlog.e(TAG, "getCpuNum failed!!!", e);
            return -1;
        }
    }

    public static int[] getRelatedCpus(int cpuIndex) {
        try {
            File file = new File(String.format(Locale.US, CPU_NODE_RELATED_CPUS, Integer.valueOf(cpuIndex)));
            if (file.exists()) {
                String content = VBoostFileUtils.readLine(file);
                if (!TextUtils.isEmpty(content)) {
                    String[] relatedCpusList = content.split(" ");
                    int length = relatedCpusList.length;
                    int[] list = new int[length];
                    for (int i = 0; i < length; i++) {
                        list[i] = Integer.parseInt(relatedCpusList[i]);
                    }
                    return list;
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getRelatedCpus failed!!!", e);
        }
        return new int[0];
    }

    public static int getCpuMinFreq(int cpuIndex) {
        try {
            File file = new File(String.format(Locale.US, CPU_NODE_INFO_MIN_FREQ, Integer.valueOf(cpuIndex)));
            if (file.exists()) {
                String content = VBoostFileUtils.readLine(file);
                if (!TextUtils.isEmpty(content)) {
                    return Integer.parseInt(content);
                }
                return -1;
            }
            return -1;
        } catch (Exception e) {
            VSlog.e(TAG, "getCpuMacFreq failed!!!", e);
            return -1;
        }
    }

    public static int getCpuMaxFreq(int cpuIndex) {
        try {
            File file = new File(String.format(Locale.US, CPU_NODE_INFO_MAX_FREQ, Integer.valueOf(cpuIndex)));
            if (file.exists()) {
                String content = VBoostFileUtils.readLine(file);
                if (!TextUtils.isEmpty(content)) {
                    return Integer.parseInt(content);
                }
                return -1;
            }
            return -1;
        } catch (Exception e) {
            VSlog.e(TAG, "getCpuMacFreq failed!!!", e);
            return -1;
        }
    }

    public static String getCpuAllowedList(int pid, int tid) throws IOException {
        String line;
        if (pid <= 0 || tid <= 0) {
            return "";
        }
        BufferedReader bufferedReader = null;
        try {
        } catch (Exception e) {
            VSlog.e(TAG, "getCpuAllowedList failed!!!", e);
        }
        try {
            try {
                File file = new File(String.format(Locale.US, CPU_ALLOWED_LIST_NODE, Integer.valueOf(pid), Integer.valueOf(tid)));
                if (file.exists()) {
                    bufferedReader = new BufferedReader(new FileReader(file));
                    do {
                        line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        }
                    } while (!line.contains("Cpus_allowed_list"));
                    if (!TextUtils.isEmpty(line)) {
                        String[] str = line.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                        if (str.length == 2) {
                            String strReplace = str[1].replace("\t", "");
                            try {
                                bufferedReader.close();
                            } catch (Exception e2) {
                                VSlog.e(TAG, "getCpuAllowedList failed!!!", e2);
                            }
                            return strReplace;
                        }
                    }
                }
            } catch (Exception e3) {
                VSlog.e(TAG, "getCpuAllowedList failed!!!", e3);
                if (bufferedReader != null) {
                    bufferedReader.close();
                }
            }
            if (bufferedReader != null) {
                bufferedReader.close();
            }
            return "";
        } catch (Throwable th) {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                } catch (Exception e4) {
                    VSlog.e(TAG, "getCpuAllowedList failed!!!", e4);
                }
            }
            throw th;
        }
    }

    public static String getThreadSVPResult(int pid, int tid) throws IOException {
        File file;
        String line;
        if (pid <= 0 || tid <= 0) {
            return "";
        }
        BufferedReader bufferedReader = null;
        try {
            try {
                try {
                    file = new File(ThreadPriorityFunction.RSC_SVP_PATH);
                } catch (Throwable th) {
                    if (bufferedReader != null) {
                        try {
                            bufferedReader.close();
                        } catch (Exception e) {
                            VSlog.e(TAG, "getThreadSVPResult failed!!!", e);
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "getThreadSVPResult failed!!!", e2);
                if (bufferedReader != null) {
                    bufferedReader.close();
                }
            }
        } catch (Exception e3) {
            VSlog.e(TAG, "getThreadSVPResult failed!!!", e3);
        }
        if (!file.exists()) {
            if (0 != 0) {
                bufferedReader.close();
            }
            return "";
        }
        bufferedReader = new BufferedReader(new FileReader(file));
        while (true) {
            line = bufferedReader.readLine();
            if (line == null || (line.contains(Integer.toString(pid)) && line.contains(Integer.toString(tid)))) {
                break;
            }
        }
        String str = TextUtils.isEmpty(line) ? "" : line;
        try {
            bufferedReader.close();
        } catch (Exception e4) {
            VSlog.e(TAG, "getThreadSVPResult failed!!!", e4);
        }
        return str;
    }
}
