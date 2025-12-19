package com.vivo.services.vboost.function.lists;

import android.content.Context;
import android.os.Bundle;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector$$ExternalSyntheticLambda0;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostInjectorImpl;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.config.VBoostConfigManager;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.utils.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CpuFreqFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_CPU_FREQ = 3;
    private static final int API_ID_SET_CPU_FREQ = 2;
    private static final String BUNDLE_KEY_ENFORCE = "enforce";
    private static final String BUNDLE_KEY_PERCENT_MAX_LIST = "percentMaxList";
    private static final String BUNDLE_KEY_PERCENT_MIN_LIST = "percentMinList";
    private static final String BUNDLE_KEY_RELATED = "related";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final int REQUEST_MAX_TIME = 10000;
    private static final int SM8650_CPU5_6_FREQ_GAP = 7872;
    private static final int SM8650_CPU5_6_MAX_FREQ_KEY = 1082147584;
    private static final int SM8650_CPU5_6_MIN_FREQ = 499200;
    private static final int SM8650_CPU5_6_MIN_FREQ_KEY = 1082131200;
    private static final String TAG = "VBoost[CpuFreqFunction]";
    private static final int TYPE_RELATES_BIG_CORE = 2;
    private static final int TYPE_RELATES_SMALL_CORE = 1;
    private static final int TYPE_RELATES_SUPER_CORE = 4;
    private static CpuFreqInfo sBigCoreFreqInfo;
    private static VivoFrameworkFactory sFactory;
    private static CpuFreqInfo sSmallCoreFreqInfo;
    private static CpuFreqInfo sSuperCoreFreqInfo;
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<AbsVivoPerfManager> sPerfLists = new SparseArray<>();

    public CpuFreqFunction(int functionId) {
        super(functionId);
        if (init()) {
            sFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            VBoostManager.getInstance().registerProcessDiedListeners(this);
            VSlog.d(TAG, dump());
        }
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "CpuFreqFunction";
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public int setBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        Integer permissionCode;
        Integer permissionCode2;
        if (bundle != null) {
            switch (apiId) {
                case 1:
                    return registerPermission(callingUid, callingPid, bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                case 2:
                    synchronized (sPermissionMap) {
                        permissionCode = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode == null || permissionCode.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to set cpu freq. callingPid:" + callingPid);
                        return 1;
                    }
                    int timeout = bundle.getInt("timeout", -1);
                    int related = bundle.getInt(BUNDLE_KEY_RELATED, -1);
                    int enforce = bundle.getInt(BUNDLE_KEY_ENFORCE, -1);
                    if (timeout <= 0 || 10000 < timeout || related < 1 || 7 < related || (((related & 1) > 0 && sSmallCoreFreqInfo == null) || (((related & 2) > 0 && sBigCoreFreqInfo == null) || (((related & 4) > 0 && sSuperCoreFreqInfo == null) || (enforce != 0 && enforce != 1))))) {
                        VSlog.w(TAG, "param err timeout:" + timeout + " related:" + related + " enforce:" + enforce + " callingPid:" + callingPid);
                        return -2;
                    }
                    if (permissionCode.intValue() == 3 && enforce == 1) {
                        VSlog.w(TAG, "don't have permission to set cpu freq. enforce:" + enforce + " callingPid:" + callingPid);
                        return 1;
                    }
                    int[] percentMinList = bundle.getIntArray(BUNDLE_KEY_PERCENT_MIN_LIST);
                    int[] percentMaxList = bundle.getIntArray(BUNDLE_KEY_PERCENT_MAX_LIST);
                    return setCpuFreq(callingPid, timeout, related, percentMinList != null ? percentMinList : new int[0], percentMaxList != null ? percentMaxList : new int[0], enforce);
                case 3:
                    synchronized (sPermissionMap) {
                        permissionCode2 = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode2 == null || permissionCode2.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to cancel cpu freq. callingPid:" + callingPid);
                        return 1;
                    }
                    return cancelCpuFreq(callingPid);
            }
        }
        return -2;
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public Bundle getBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        return new Bundle();
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- InitInfo -----------------------------");
            pw.println(dump());
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- PerfLists -----------------------------");
            synchronized (sPerfLists) {
                pw.println(sPerfLists);
                int size = sPerfLists.size();
                int i = 0;
                while (true) {
                    if (i >= size) {
                        break;
                    }
                    AbsVivoPerfManager perf = sPerfLists.get(sPerfLists.keyAt(i));
                    if (perf == null) {
                        i++;
                    } else {
                        String perfDump = perf.perfDump(-1);
                        if (!TextUtils.isEmpty(perfDump)) {
                            pw.println(perfDump);
                        }
                    }
                }
            }
        }
    }

    private boolean init() {
        Bundle bundle = VBoostInjectorImpl.getInstance().getBundle(-1, -1, FunctionManager.FUNCTION_ID_CPU_INFO, 1, null);
        int i = 0;
        if (bundle == null) {
            return false;
        }
        int smallCoreMinFreq = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_SMALL_CORE_MIN_FREQ, -1);
        int smallCoreFreqGap = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_SMALL_CORE_FREQ_GAP, -1);
        if (smallCoreMinFreq > 0 && smallCoreFreqGap > 0) {
            try {
                sSmallCoreFreqInfo = new CpuFreqInfo(i, smallCoreMinFreq, smallCoreFreqGap / 100);
            } catch (Exception e) {
                return false;
            }
        }
        int bigCoreMinFreq = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_BIG_CORE_MIN_FREQ, -1);
        int bigCoreFreqGap = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_BIG_CORE_FREQ_GAP, -1);
        int i2 = 1;
        if (bigCoreMinFreq > 0 && bigCoreFreqGap > 0) {
            try {
                sBigCoreFreqInfo = new CpuFreqInfo(i2, bigCoreMinFreq, bigCoreFreqGap / 100);
            } catch (Exception e2) {
                return false;
            }
        }
        int superCoreMinFreq = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_SUPER_CORE_MIN_FREQ, -1);
        int superCoreFreqGap = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_SUPER_CORE_FREQ_GAP, -1);
        if (superCoreMinFreq > 0 && superCoreFreqGap > 0) {
            try {
                sSuperCoreFreqInfo = new CpuFreqInfo(2, superCoreMinFreq, superCoreFreqGap / 100);
            } catch (Exception e3) {
                return false;
            }
        }
        return true;
    }

    private String dump() {
        StringBuilder buffer = new StringBuilder();
        if (sSmallCoreFreqInfo != null) {
            buffer.append("SmallCore ");
            buffer.append(sSmallCoreFreqInfo);
            buffer.append(";");
        }
        if (sBigCoreFreqInfo != null) {
            buffer.append("BigCore ");
            buffer.append(sBigCoreFreqInfo);
            buffer.append(";");
        }
        if (sSuperCoreFreqInfo != null) {
            buffer.append("SuperCore ");
            buffer.append(sSuperCoreFreqInfo);
            buffer.append(";");
        }
        return buffer.toString();
    }

    private int registerPermission(int callingUid, int callingPid, String pkgName) {
        ProcessInfo pi = VBoostManager.getInstance().getProcessInfoByPid(callingPid);
        if (pi == null || TextUtils.isEmpty(pkgName) || !pkgName.equals(pi.mPkgName)) {
            VSlog.w(TAG, "registerPermission. request pkgName go wrong:" + pkgName + " callingPid:" + callingPid);
            return -2;
        }
        if (sFactory == null) {
            return -1;
        }
        synchronized (sPerfLists) {
            if (sPerfLists.get(callingPid) == null) {
                AbsVivoPerfManager perf = sFactory.getVivoPerfManager((Context) null);
                if (perf == null) {
                    return -1;
                }
                sPerfLists.put(callingPid, perf);
            }
            synchronized (sPermissionMap) {
                Integer permissionCode = sPermissionMap.get(pkgName);
                if (permissionCode == null) {
                    int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_CPU_FREQ);
                    sPermissionMap.put(pkgName, Integer.valueOf(code));
                    return code;
                }
                return permissionCode.intValue();
            }
        }
    }

    private int setCpuFreq(int callingPid, int timeout, int related, int[] percentMinList, int[] percentMaxList, int enforce) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        int[] params = getParams(related, percentMinList, percentMaxList, enforce);
        if (params != null && params.length >= 2) {
            VSlog.d(TAG, "setCpuFreq callingPid:" + callingPid + " timeout:" + timeout + " params:" + Arrays.toString(params));
            try {
                Trace.traceBegin(64L, "VBoost setCpuFreq:" + Arrays.toString(params));
                return perf.perfLockAcquire(timeout, params) > 0 ? 0 : -2;
            } catch (Exception e) {
            } finally {
                Trace.traceEnd(64L);
            }
        } else {
            VSlog.w(TAG, "setCpuFreq failed params:" + (params != null ? Arrays.toString(params) : "[]"));
        }
        return -2;
    }

    private int cancelCpuFreq(int callingPid) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        VSlog.d(TAG, "cancelCpuFreq callingPid:" + callingPid);
        try {
            Trace.traceBegin(64L, "VBoost cancelCpuFreq:" + callingPid);
            return perf.perfLockRelease() > 0 ? 0 : -2;
        } catch (Exception e) {
            return -2;
        } finally {
            Trace.traceEnd(64L);
        }
    }

    private int[] getParams(int related, int[] percentMinList, int[] percentMaxList, int enforce) {
        int percentMax;
        List<Integer> params = new ArrayList<>();
        int minListLength = percentMinList.length;
        int maxListLength = percentMaxList.length;
        for (int i = 0; i < 3; i++) {
            CpuFreqInfo cpuFreqInfo = null;
            switch (i) {
                case 0:
                    if ((related & 1) > 0) {
                        cpuFreqInfo = sSmallCoreFreqInfo;
                        break;
                    }
                    break;
                case 1:
                    if ((related & 2) > 0) {
                        cpuFreqInfo = sBigCoreFreqInfo;
                        break;
                    }
                    break;
                case 2:
                    if ((related & 4) > 0) {
                        cpuFreqInfo = sSuperCoreFreqInfo;
                        break;
                    }
                    break;
            }
            if (cpuFreqInfo != null) {
                int percentMin = 0;
                if (minListLength > i && (percentMin = percentMinList[i]) != 0) {
                    if (percentMin < 0 || percentMin > 100) {
                        return new int[0];
                    }
                    params.add(Integer.valueOf(cpuFreqInfo.getMinFreqKey()));
                    params.add(Integer.valueOf((cpuFreqInfo.mMinFreq + (percentMin == 1 ? 0 : cpuFreqInfo.mFreqGap * percentMin)) / 1000));
                    if (cpuFreqInfo.mCpuType == 0 && "SM8650".equals(DeviceUtils.getPlatform())) {
                        params.add(Integer.valueOf(SM8650_CPU5_6_MIN_FREQ_KEY));
                        params.add(Integer.valueOf(((percentMin == 1 ? 0 : percentMin * SM8650_CPU5_6_FREQ_GAP) + SM8650_CPU5_6_MIN_FREQ) / 1000));
                    }
                }
                if (maxListLength > i && (percentMax = percentMaxList[i]) != 0) {
                    if ((percentMin != 0 && percentMin > percentMax) || percentMax < 0 || percentMax > 100) {
                        return new int[0];
                    }
                    params.add(Integer.valueOf(cpuFreqInfo.getMaxFreqKey()));
                    int value = (cpuFreqInfo.mMinFreq + (percentMax != 1 ? cpuFreqInfo.mFreqGap * percentMax : 0)) / 1000;
                    params.add(Integer.valueOf(value));
                    if (cpuFreqInfo.mCpuType == 1 && "SM8650".equals(DeviceUtils.getPlatform())) {
                        params.add(Integer.valueOf(SM8650_CPU5_6_MAX_FREQ_KEY));
                        params.add(Integer.valueOf(value));
                    }
                }
            }
        }
        return params.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray();
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        if (pid > 0) {
            synchronized (sPerfLists) {
                sPerfLists.remove(pid);
            }
        }
    }

    private static class CpuFreqInfo {
        private static final int BIG_CPU_MAX_FREQ_KEY = 1082146816;
        private static final int BIG_CPU_MIN_FREQ_KEY = 1082130432;
        private static final int CPU_TYPE_BIG_CORE = 1;
        private static final int CPU_TYPE_SMALL_CORE = 0;
        private static final int CPU_TYPE_SUPER_CORE = 2;
        private static final int SMALL_CPU_MAX_FREQ_KEY = 1082147072;
        private static final int SMALL_CPU_MIN_FREQ_KEY = 1082130688;
        private static final int SUPER_CPU_MAX_FREQ_KEY = 1082147328;
        private static final int SUPER_CPU_MIN_FREQ_KEY = 1082130944;
        private final int mCpuType;
        private final int mFreqGap;
        private final int mMinFreq;

        private CpuFreqInfo(int cpuType, int minFreq, int freqGap) throws Exception {
            if (cpuType != 0 && cpuType != 1 && cpuType != 2) {
                throw new Exception("cpuType err");
            }
            this.mCpuType = cpuType;
            this.mMinFreq = minFreq;
            this.mFreqGap = freqGap;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getMinFreqKey() {
            switch (this.mCpuType) {
                case 0:
                    return SMALL_CPU_MIN_FREQ_KEY;
                case 1:
                    return BIG_CPU_MIN_FREQ_KEY;
                case 2:
                    return SUPER_CPU_MIN_FREQ_KEY;
                default:
                    return 0;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getMaxFreqKey() {
            switch (this.mCpuType) {
                case 0:
                    return 1082147072;
                case 1:
                    return 1082146816;
                case 2:
                    return 1082147328;
                default:
                    return 0;
            }
        }

        public String toString() {
            return "CpuFreqInfo{mMinFreq=" + this.mMinFreq + ", mFreqGap=" + this.mFreqGap + ", mCpuType=" + this.mCpuType + '}';
        }
    }
}
