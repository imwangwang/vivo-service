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
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GpuFreqFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_GPU_FREQ = 3;
    private static final int API_ID_SET_GPU_FREQ = 2;
    private static final String BUNDLE_KEY_LEVEL_MAX = "levelMax";
    private static final String BUNDLE_KEY_LEVEL_MIN = "levelMin";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final int GPU_MAX_LEVEL_KEY = 1115717632;
    private static final int GPU_MIN_LEVEL_KEY = 1115701248;
    private static final int REQUEST_MAX_TIME = 10000;
    private static final String TAG = "VBoost[GpuFreqFunction]";
    private static VivoFrameworkFactory sFactory;
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<AbsVivoPerfManager> sPerfLists = new SparseArray<>();
    private static final List<Long> sGpuFreqLists = new ArrayList();

    public GpuFreqFunction(int functionId) {
        super(functionId);
        if (init()) {
            sFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            VBoostManager.getInstance().registerProcessDiedListeners(this);
            VSlog.d(TAG, dumpGpuInfo());
        }
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "GpuFreqFunction";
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
                        VSlog.w(TAG, "don't have permission to set gpu freq. callingPid:" + callingPid);
                        return 1;
                    }
                    int timeout = bundle.getInt("timeout", -1);
                    int levelMin = bundle.getInt(BUNDLE_KEY_LEVEL_MIN, -1);
                    int levelMax = bundle.getInt(BUNDLE_KEY_LEVEL_MAX, -1);
                    int size = sGpuFreqLists.size();
                    if (timeout <= 0 || 10000 < timeout || levelMin < -1 || size <= levelMin || ((levelMax != -1 && levelMax < levelMin) || (levelMin == -1 && levelMax == -1))) {
                        VSlog.w(TAG, "param err timeout:" + timeout + " levelMin:" + levelMin + " levelMax:" + levelMax + " callingPid:" + callingPid);
                        return -2;
                    }
                    if (permissionCode.intValue() == 3 && levelMax != -1) {
                        VSlog.w(TAG, "don't have permission to set gpu freq. levelMax:" + levelMax + " callingPid:" + callingPid);
                        return 1;
                    }
                    return setGpuFreq(callingPid, timeout, levelMin, levelMax);
                case 3:
                    synchronized (sPermissionMap) {
                        permissionCode2 = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode2 == null || permissionCode2.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to cancel gpu freq. callingPid:" + callingPid);
                        return 1;
                    }
                    return cancelGpuFreq(callingPid);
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
            pw.println(dumpGpuInfo());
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

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        if (pid > 0) {
            synchronized (sPerfLists) {
                sPerfLists.remove(pid);
            }
        }
    }

    private boolean init() {
        long[] gpuFreqLists;
        Bundle bundle = VBoostInjectorImpl.getInstance().getBundle(-1, -1, FunctionManager.FUNCTION_ID_GPU_INFO, 1, null);
        if (bundle != null && (gpuFreqLists = bundle.getLongArray(GpuInfoFunction.BUNDLE_KEY_GPU_FREQ_LIST)) != null && gpuFreqLists.length > 0) {
            sGpuFreqLists.addAll((Collection) Arrays.stream(gpuFreqLists).boxed().collect(Collectors.toList()));
            return true;
        }
        return false;
    }

    private String dumpGpuInfo() {
        StringBuilder buffer = new StringBuilder();
        int level = -1;
        Iterator<Long> it = sGpuFreqLists.iterator();
        while (it.hasNext()) {
            long freq = it.next().longValue();
            level++;
            buffer.append("level:").append(level).append(",freq:").append(freq).append("\n");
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
                    int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_GPU_FREQ);
                    sPermissionMap.put(pkgName, Integer.valueOf(code));
                    return code;
                }
                return permissionCode.intValue();
            }
        }
    }

    private int setGpuFreq(int callingPid, int timeout, int levelMin, int levelMax) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        int[] params = getParams(levelMin, levelMax);
        if (params != null && params.length >= 2) {
            VSlog.d(TAG, "setGpuFreq callingPid:" + callingPid + " timeout:" + timeout + " params:" + Arrays.toString(params));
            try {
                Trace.traceBegin(64L, "VBoost setGpuFreq:" + Arrays.toString(params));
                return perf.perfLockAcquire(timeout, params) > 0 ? 0 : -2;
            } catch (Exception e) {
            } finally {
                Trace.traceEnd(64L);
            }
        } else {
            VSlog.w(TAG, "setGpuFreq failed params:" + (params != null ? Arrays.toString(params) : "[]"));
        }
        return -2;
    }

    private int cancelGpuFreq(int callingPid) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        VSlog.d(TAG, "cancelGpuFreq callingPid:" + callingPid);
        try {
            Trace.traceBegin(64L, "VBoost cancelGpuFreq:" + callingPid);
            return perf.perfLockRelease() > 0 ? 0 : -2;
        } catch (Exception e) {
            return -2;
        } finally {
            Trace.traceEnd(64L);
        }
    }

    private int[] getParams(int levelMin, int levelMax) {
        List<Integer> params = new ArrayList<>();
        if (levelMin != -1) {
            params.add(1115701248);
            params.add(Integer.valueOf(levelMin));
        }
        if (levelMax != -1) {
            params.add(1115717632);
            params.add(Integer.valueOf(levelMax));
        }
        return params.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray();
    }
}
