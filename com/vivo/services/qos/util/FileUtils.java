package com.vivo.services.qos.util;

import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.util.JniTool;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FileUtils {
    private static final String CPU_NODE_CAPACITY = "/sys/devices/system/cpu/cpu%d/cpu_capacity";
    private static final String CPU_SAGE_PATH = "/sys/rsc/svp/cpu_usage";
    public static String CPU_SUPPER_STATUS = null;
    private static final String TAG = "PerfQoS[FileUtils]";
    public static final int[] VPERF_VIVO_CPU_SUPPER_BIG_CORE = {1090552320, 0};
    public static final int CPU_CORES = Runtime.getRuntime().availableProcessors();
    public static final ArrayList<Integer> CPU_SUPPER_CORES = new ArrayList<>();

    public static int getCpuLoading() {
        try {
            File file = new File(CPU_SAGE_PATH);
            if (file.exists()) {
                String data = readKernelNode(file.getPath());
                if (!TextUtils.isEmpty(data)) {
                    String[] list = data.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (list.length > 0) {
                        String[] cpuUsageList = list[0].split(" ");
                        int allUsage = 0;
                        for (String singleUsage : cpuUsageList) {
                            allUsage += Integer.parseInt(singleUsage);
                        }
                        return allUsage / cpuUsageList.length;
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getCpuLoading failed!!!", e);
        }
        return 0;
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

    public static String readKernelNode(String path) {
        if (!TextUtils.isEmpty(path)) {
            try {
                String result = JniTool.readFile(path);
                if (result != null && !result.isEmpty()) {
                    return result.replaceAll("[\t\n\r]", "");
                }
                return null;
            } catch (Exception e) {
                VSlog.e(TAG, "readKernelNode failed!!!", e);
                return null;
            }
        }
        return null;
    }

    public static void getCpuSupperCore() throws NumberFormatException {
        for (int cpuIndex = 0; cpuIndex < CPU_CORES; cpuIndex++) {
            try {
                File file = new File(String.format(Locale.US, CPU_NODE_CAPACITY, Integer.valueOf(cpuIndex)));
                if (file.exists()) {
                    String data = readLine(file);
                    if (!TextUtils.isEmpty(data)) {
                        int capacity = Integer.parseInt(data);
                        if (capacity == 1024) {
                            CPU_SUPPER_CORES.add(Integer.valueOf(cpuIndex));
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "getCpuSupperCore failed!!!", e);
                return;
            }
        }
        if (CPU_SUPPER_CORES.size() > 0) {
            int cpuSupperNum = 0;
            Iterator<Integer> it = CPU_SUPPER_CORES.iterator();
            while (it.hasNext()) {
                Integer value = it.next();
                cpuSupperNum |= 1 << value.intValue();
            }
            CPU_SUPPER_STATUS = Integer.toHexString(cpuSupperNum);
        }
    }
}
