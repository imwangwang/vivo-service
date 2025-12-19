package com.vivo.services.vboost.function.lists;

import android.content.Context;
import android.os.Bundle;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.config.VBoostConfigManager;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.utils.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.HashMap;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CpuLimitFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_CPU_LIMIT = 3;
    private static final int API_ID_SET_CPU_LIMIT = 2;
    private static final String BUNDLE_KEY_LEVEL = "level";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final int REQUEST_MAX_TIME = 10000;
    private static final String TAG = "VBoost[CpuLimitFunction]";
    private static final int VPERF_VIVO_CPU_LIMIT_CONTROL = -268432384;
    private static VivoFrameworkFactory sFactory;
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<AbsVivoPerfManager> sPerfLists = new SparseArray<>();

    public CpuLimitFunction(int functionId) {
        super(functionId);
        if (DeviceUtils.kernelSupportVersion() >= 1) {
            sFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            VBoostManager.getInstance().registerProcessDiedListeners(this);
        }
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "CpuLimitFunction";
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
                        VSlog.w(TAG, "don't have permission to set cpu limit. callingPid:" + callingPid);
                        return 1;
                    }
                    int timeout = bundle.getInt("timeout", -1);
                    int level = bundle.getInt(BUNDLE_KEY_LEVEL, -1);
                    if (timeout <= 0 || 10000 < timeout || level < 1 || 6 < level) {
                        VSlog.w(TAG, "param err timeout:" + timeout + " level:" + level + " callingPid:" + callingPid);
                        return -2;
                    }
                    if ((permissionCode.intValue() == 3 && level > 4) || (permissionCode.intValue() == 4 && level > 5)) {
                        VSlog.w(TAG, "don't have permission to set cpu limit. level:" + level + " callingPid:" + callingPid);
                        return 1;
                    }
                    return setCpuLimit(callingPid, timeout, -268432384, 88000009 + level);
                case 3:
                    synchronized (sPermissionMap) {
                        permissionCode2 = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode2 == null || permissionCode2.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to cancel cpu limit. callingPid:" + callingPid);
                        return 1;
                    }
                    return cancelCpuLimit(callingPid);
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
            pw.println("support cpu limit:" + (DeviceUtils.kernelSupportVersion() >= 1));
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
                    int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_CPU_LIMIT);
                    sPermissionMap.put(pkgName, Integer.valueOf(code));
                    return code;
                }
                return permissionCode.intValue();
            }
        }
    }

    private int setCpuLimit(int callingPid, int timeout, int... params) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        VSlog.d(TAG, "setCpuLimit callingPid:" + callingPid + " timeout:" + timeout + " params:" + Arrays.toString(params));
        try {
            Trace.traceBegin(64L, "VBoost setCpuLimit:" + Arrays.toString(params));
            return perf.perfLockAcquire(timeout, params) > 0 ? 0 : -2;
        } catch (Exception e) {
            return -2;
        } finally {
            Trace.traceEnd(64L);
        }
    }

    private int cancelCpuLimit(int callingPid) {
        AbsVivoPerfManager perf;
        synchronized (sPerfLists) {
            perf = sPerfLists.get(callingPid);
        }
        if (perf == null) {
            return -1;
        }
        VSlog.d(TAG, "cancelCpuLimit callingPid:" + callingPid);
        try {
            Trace.traceBegin(64L, "VBoost cancelCpuLimit:" + callingPid);
            return perf.perfLockRelease() > 0 ? 0 : -2;
        } catch (Exception e) {
            return -2;
        } finally {
            Trace.traceEnd(64L);
        }
    }
}
