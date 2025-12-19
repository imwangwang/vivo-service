package com.vivo.services.rms;

import android.os.SystemProperties;
import android.util.ArrayMap;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class Platform {
    public static final int CPUCTL_32BIT_LIMIT = 1;
    public static final int CPU_CLUSTER_0_6_2 = 7;
    public static final int CPU_CLUSTER_2_6 = 6;
    public static final int CPU_CLUSTER_3_5 = 5;
    public static final int CPU_CLUSTER_4_0 = 0;
    public static final int CPU_CLUSTER_4_4 = 1;
    public static final int CPU_CLUSTER_4_4_INVERSE = 3;
    public static final int CPU_CLUSTER_6_2 = 2;
    public static final int CPU_CLUSTER_6_2_INVERSE = 4;
    public static final int CPU_CLUSTER_UNKNOW = -1;
    private static final int PERFORMANCE_LEVEL_HIGH = 3;
    private static final int PERFORMANCE_LEVEL_LOW = 0;
    private static final int PERFORMANCE_LEVEL_MIDDLE = 2;
    private static final int PERFORMANCE_LEVEL_NORMAL = 1;
    private static final int PERFORMANCE_LEVEL_UNKNOWN = -1;
    private static SysInfo SYS_INFO = null;
    public static final String VIVO_PLATFORM_INFO_PROP = "persist.sys.vivo.platform_info";
    public static final String PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM);
    private static final boolean OVERSEAS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    static {
        ArrayMap<String, SysInfo> infos = new ArrayMap<>();
        infos.put("SM8250", new SysInfo(1, 3));
        infos.put("SM8150", new SysInfo(1, 3));
        infos.put("SDM845", new SysInfo(1, 3));
        infos.put("MTK6885", new SysInfo(1, 3));
        infos.put("SM8350", new SysInfo(1, 3));
        infos.put("MTK6891", new SysInfo(1, 3));
        infos.put("MTK6983", new SysInfo(1, 3, 1));
        infos.put("MTK6985", new SysInfo(1, 3));
        infos.put("MTK6893", new SysInfo(1, 3));
        infos.put("MTK6895", new SysInfo(1, 3));
        infos.put("SM8450", new SysInfo(1, 3, 1));
        infos.put("SM8475", new SysInfo(1, 3, 1));
        infos.put("SM8550", new SysInfo(5, 3));
        infos.put("SM8635", new SysInfo(5, 3));
        infos.put("SM8650", new SysInfo(6, 3));
        infos.put("SM8750", new SysInfo(7, 3));
        infos.put("MTK6989", new SysInfo(1, 3));
        infos.put("MTK8796", new SysInfo(1, 3));
        infos.put("MTK6991", new SysInfo(1, 3));
        infos.put("MTK6899", new SysInfo(1, 3));
        infos.put("ERD9815", new SysInfo(1, 2));
        infos.put("SM7250", new SysInfo(2, 2));
        infos.put("MTK6875", new SysInfo(1, 2));
        infos.put("MTK6877", new SysInfo(2, 2));
        infos.put("SDM710", new SysInfo(2, 2));
        infos.put("ERD880", new SysInfo(2, 2));
        infos.put("SM7150", new SysInfo(2, 2));
        infos.put("SM7125", new SysInfo(2, 2));
        infos.put("ERD9630", new SysInfo(2, 2));
        infos.put("SM7325", new SysInfo(1, 2));
        infos.put("SM7550", new SysInfo(1, 2));
        infos.put("MTK6886", new SysInfo(2, 2));
        infos.put("MTK6878", new SysInfo(1, 2));
        infos.put("SDM660", new SysInfo(1, 1));
        infos.put("SM6375", new SysInfo(2, 1));
        infos.put("SM6150", new SysInfo(2, 1));
        infos.put("MTK6771", new SysInfo(1, 1));
        infos.put("MTK6771T", new SysInfo(1, 1));
        infos.put("MTK6785", new SysInfo(2, 1));
        infos.put("MTK6781", new SysInfo(2, 1));
        infos.put("MTK6789", new SysInfo(2, 1));
        infos.put("MTK6855", new SysInfo(2, 1));
        infos.put("MTK6768", new SysInfo(2, 0));
        infos.put("MTK6765", new SysInfo(3, 0));
        infos.put("MTK6853", new SysInfo(2, 0));
        infos.put("SM6225", new SysInfo(1, 0));
        infos.put("SM6125", new SysInfo(1, 0));
        infos.put("SM4250", new SysInfo(1, 0));
        infos.put("SM4350", new SysInfo(2, 0));
        infos.put("SDM439", new SysInfo(3, 0));
        infos.put("MTK6769", new SysInfo(2, 0));
        infos.put("MTK6833", new SysInfo(2, 0));
        infos.put("MTK6835", new SysInfo(2, 0));
        infos.put("SM4375", new SysInfo(2, 0));
        infos.put("SM4450", new SysInfo(2, 0));
        infos.put("UMS9230", new SysInfo(2, 0));
        infos.put("MTK8798", new SysInfo(1, 3, 1));
        infos.put("MTK8799", new SysInfo(1, 3, 1));
        SYS_INFO = infos.getOrDefault(PLATFORM, new SysInfo(-1, -1));
        SystemProperties.set(VIVO_PLATFORM_INFO_PROP, SYS_INFO.cluster + "/" + SYS_INFO.perf);
    }

    public static boolean isOverSeas() {
        return OVERSEAS;
    }

    public static int getCpuCluster() {
        return SYS_INFO.cluster;
    }

    public static int[] getBigCore() {
        if (SYS_INFO.cluster == 1) {
            int[] bigCoreData = {4, 6};
            return bigCoreData;
        }
        if (SYS_INFO.cluster == 5) {
            int[] bigCoreData2 = {3, 6};
            return bigCoreData2;
        }
        if (SYS_INFO.cluster == 6) {
            int[] bigCoreData3 = {2, 6};
            return bigCoreData3;
        }
        if (SYS_INFO.cluster != 7) {
            return null;
        }
        int[] bigCoreData4 = {0, 5};
        return bigCoreData4;
    }

    public static boolean isTwoBigcoreDevice() {
        return SYS_INFO.cluster == 2 || SYS_INFO.cluster == 4;
    }

    public static boolean isHighPerfDevice() {
        return SYS_INFO.perf >= 3;
    }

    public static boolean isMiddlePerfDevice() {
        return SYS_INFO.perf >= 2;
    }

    public static boolean isLowPerfDevice() {
        return SYS_INFO.perf == 0;
    }

    public static boolean is32BitLimitDevice() {
        return SYS_INFO.cpuctlLimit == 1;
    }

    private static class SysInfo {
        public int cluster;
        public int cpuctlLimit;
        public int perf;

        public SysInfo(int inCluster, int inPerf) {
            this.cluster = inCluster;
            this.perf = inPerf;
            this.cpuctlLimit = 0;
        }

        public SysInfo(int inCluster, int inPerf, int inCpuctlLimit) {
            this.cluster = inCluster;
            this.perf = inPerf;
            this.cpuctlLimit = inCpuctlLimit;
        }
    }
}
