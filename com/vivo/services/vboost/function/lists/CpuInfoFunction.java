package com.vivo.services.vboost.function.lists;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.utils.CpuInfoUtils;
import com.vivo.services.vboost.utils.DeviceUtils;
import com.vivo.services.vboost.utils.VBoostFileUtils;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.regex.Pattern;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CpuInfoFunction extends BaseFunction {
    public static final int API_ID_GET_CPU_INFO = 1;
    public static final String BUNDLE_KEY_BIG_CORE_FREQ_GAP = "bigCoreFreqGap";
    public static final String BUNDLE_KEY_BIG_CORE_LIST = "bigCoreList";
    public static final String BUNDLE_KEY_BIG_CORE_MAX_FREQ = "bigCoreMaxFreq";
    public static final String BUNDLE_KEY_BIG_CORE_MIN_FREQ = "bigCoreMinFreq";
    public static final String BUNDLE_KEY_CPU_NUM = "cpuNum";
    public static final String BUNDLE_KEY_CPU_SET_LIST = "cpuSetList";
    public static final String BUNDLE_KEY_SMALL_CORE_FREQ_GAP = "smallCoreFreqGap";
    public static final String BUNDLE_KEY_SMALL_CORE_LIST = "smallCoreList";
    public static final String BUNDLE_KEY_SMALL_CORE_MAX_FREQ = "smallCoreMaxFreq";
    public static final String BUNDLE_KEY_SMALL_CORE_MIN_FREQ = "smallCoreMinFreq";
    public static final String BUNDLE_KEY_SUPER_CORE_FREQ_GAP = "superCoreFreqGap";
    public static final String BUNDLE_KEY_SUPER_CORE_LIST = "superCoreList";
    public static final String BUNDLE_KEY_SUPER_CORE_MAX_FREQ = "superCoreMaxFreq";
    public static final String BUNDLE_KEY_SUPER_CORE_MIN_FREQ = "superCoreMinFreq";
    private static final String TAG = "VBoost[CpuInfoFunction]";
    private static final SparseArray<CpuInfo> sCpuInfoMap = new SparseArray<>();
    private static String[] sCpuSetLists = new String[0];
    private static int sCpuNum = -1;

    public CpuInfoFunction(int functionId) {
        super(functionId);
        initCpuInfo();
        VSlog.d(TAG, dumpCpuInfo());
        initCpuSetInfo();
        VSlog.d(TAG, dumpCpuSetInfo());
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "CpuInfoFunction";
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public int setBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        return -1;
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public Bundle getBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        if (apiId == 1) {
            return getCpuInfo();
        }
        return new Bundle();
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- CpuInfo -----------------------------");
            pw.println(dumpCpuInfo());
            pw.println("----------------------------- CpuSetInfo -----------------------------");
            pw.println("String[0]:l-background, String[1]:background, String[2]:system-background, String[3]:h-background, String[4]:l-foreground, String[5]:foreground, String[6]:top-app, String[7]:restricted");
            pw.println(dumpCpuSetInfo());
        }
    }

    private String dumpCpuInfo() {
        int size = sCpuInfoMap.size();
        StringBuilder buffer = new StringBuilder();
        for (int i = 0; i < size; i++) {
            CpuInfo cpuInfo = sCpuInfoMap.get(sCpuInfoMap.keyAt(i));
            if (cpuInfo != null) {
                buffer.append(cpuInfo);
                buffer.append(";");
            }
        }
        return buffer.toString();
    }

    private String dumpCpuSetInfo() {
        return "CpuSetInfo{cpuSetList=" + Arrays.toString(sCpuSetLists) + '}';
    }

    private void initCpuInfo() {
        int[] relatedCpus;
        int minFreq;
        int maxFreq;
        sCpuNum = CpuInfoUtils.getCpuNum();
        if (sCpuNum > 0) {
            int length = 0;
            for (int i = 0; i < 3; i++) {
                if (length < sCpuNum) {
                    if (i == 1 && "SM8650".equals(DeviceUtils.getPlatform())) {
                        relatedCpus = new int[]{2, 3, 4, 5, 6};
                    } else {
                        relatedCpus = CpuInfoUtils.getRelatedCpus(length);
                    }
                    int num = relatedCpus.length;
                    if (num > 0 && length + num <= sCpuNum && (minFreq = CpuInfoUtils.getCpuMinFreq(length)) > 0 && (maxFreq = CpuInfoUtils.getCpuMaxFreq(length)) > 0 && minFreq < maxFreq && !sCpuInfoMap.contains(maxFreq)) {
                        try {
                            sCpuInfoMap.put(maxFreq, new CpuInfo(-1, relatedCpus, minFreq, maxFreq));
                            length += num;
                        } catch (Exception e) {
                        }
                    }
                }
            }
            int size = sCpuInfoMap.size();
            if (length != sCpuNum || size <= 0 || 3 < size) {
                sCpuInfoMap.clear();
                return;
            }
            CpuInfo smallCoreCpuInfo = sCpuInfoMap.get(sCpuInfoMap.keyAt(0));
            smallCoreCpuInfo.mCpuType = 0;
            if (size >= 2) {
                CpuInfo bigCoreCpuInfo = sCpuInfoMap.get(sCpuInfoMap.keyAt(1));
                bigCoreCpuInfo.mCpuType = 1;
            }
            if (size == 3) {
                CpuInfo superCoreCpuInfo = sCpuInfoMap.get(sCpuInfoMap.keyAt(2));
                superCoreCpuInfo.mCpuType = 2;
            }
        }
    }

    private void initCpuSetInfo() {
        File file;
        try {
            String[] cpuSetLists = new String[8];
            for (int i = 0; i < 8; i++) {
                switch (i) {
                    case 0:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND);
                        break;
                    case 1:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_BACKGROUND);
                        break;
                    case 2:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND);
                        break;
                    case 3:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND);
                        break;
                    case 4:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND);
                        break;
                    case 5:
                        file = new File("/dev/cpuset/foreground/cpus");
                        break;
                    case 6:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_TOP_APP);
                        break;
                    case 7:
                        file = new File(CpuInfoUtils.CPU_SET_NODE_RESTRICTED);
                        break;
                    default:
                        return;
                }
                String cpuSet = file.exists() ? VBoostFileUtils.readLine(file) : null;
                if (!TextUtils.isEmpty(cpuSet)) {
                    String[] list = cpuSet.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    for (String s : list) {
                        if (!Pattern.matches("[0-9]-[0-9]", s)) {
                            return;
                        }
                    }
                    cpuSetLists[i] = cpuSet;
                } else {
                    return;
                }
            }
            sCpuSetLists = cpuSetLists;
        } catch (Exception e) {
            VSlog.e(TAG, "initCpuSetInfo failed!!!", e);
        }
    }

    private Bundle getCpuInfo() {
        Bundle bundle = new Bundle();
        if (sCpuNum != -1) {
            bundle.putInt(BUNDLE_KEY_CPU_NUM, sCpuNum);
            int size = sCpuInfoMap.size();
            for (int i = 0; i < size; i++) {
                CpuInfo cpuInfo = sCpuInfoMap.get(sCpuInfoMap.keyAt(i));
                if (cpuInfo != null) {
                    switch (cpuInfo.mCpuType) {
                        case 0:
                            bundle.putIntArray(BUNDLE_KEY_SMALL_CORE_LIST, cpuInfo.mCpuLists);
                            bundle.putInt(BUNDLE_KEY_SMALL_CORE_MIN_FREQ, cpuInfo.mMinFreq);
                            bundle.putInt(BUNDLE_KEY_SMALL_CORE_MAX_FREQ, cpuInfo.mMaxFreq);
                            bundle.putInt(BUNDLE_KEY_SMALL_CORE_FREQ_GAP, cpuInfo.mFreqGap);
                            break;
                        case 1:
                            bundle.putIntArray(BUNDLE_KEY_BIG_CORE_LIST, cpuInfo.mCpuLists);
                            bundle.putInt(BUNDLE_KEY_BIG_CORE_MIN_FREQ, cpuInfo.mMinFreq);
                            bundle.putInt(BUNDLE_KEY_BIG_CORE_MAX_FREQ, cpuInfo.mMaxFreq);
                            bundle.putInt(BUNDLE_KEY_BIG_CORE_FREQ_GAP, cpuInfo.mFreqGap);
                            break;
                        case 2:
                            bundle.putIntArray(BUNDLE_KEY_SUPER_CORE_LIST, cpuInfo.mCpuLists);
                            bundle.putInt(BUNDLE_KEY_SUPER_CORE_MIN_FREQ, cpuInfo.mMinFreq);
                            bundle.putInt(BUNDLE_KEY_SUPER_CORE_MAX_FREQ, cpuInfo.mMaxFreq);
                            bundle.putInt(BUNDLE_KEY_SUPER_CORE_FREQ_GAP, cpuInfo.mFreqGap);
                            break;
                    }
                }
            }
        }
        if (sCpuSetLists.length > 0) {
            bundle.putStringArray(BUNDLE_KEY_CPU_SET_LIST, sCpuSetLists);
        }
        return bundle;
    }

    private static class CpuInfo {
        private static final int CPU_TYPE_BIG_CORE = 1;
        private static final int CPU_TYPE_SMALL_CORE = 0;
        private static final int CPU_TYPE_SUPER_CORE = 2;
        private final int[] mCpuLists;
        private int mCpuType;
        private final int mFreqGap;
        private final int mMaxFreq;
        private final int mMinFreq;

        private CpuInfo(int cpuType, int[] CpuLists, int minFreq, int maxFreq) throws Exception {
            if (minFreq > maxFreq) {
                throw new Exception("minFreq > maxFreq");
            }
            this.mCpuType = cpuType;
            this.mCpuLists = CpuLists;
            this.mMinFreq = minFreq;
            this.mMaxFreq = maxFreq;
            this.mFreqGap = maxFreq - minFreq;
        }

        public String toString() {
            return "CpuInfo{mCpuLists=" + Arrays.toString(this.mCpuLists == null ? new int[0] : this.mCpuLists) + ", mMinFreq=" + this.mMinFreq + ", mMaxFreq=" + this.mMaxFreq + ", mFreqGap=" + this.mFreqGap + ", mCpuType=" + this.mCpuType + '}';
        }
    }
}
