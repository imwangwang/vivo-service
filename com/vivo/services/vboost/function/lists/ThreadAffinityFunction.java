package com.vivo.services.vboost.function.lists;

import android.os.Bundle;
import android.os.Handler;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector$$ExternalSyntheticLambda0;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostInjectorImpl;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.VBoostThread;
import com.vivo.services.vboost.config.VBoostConfigManager;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.utils.CpuInfoUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.stream.Collectors;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ThreadAffinityFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_THREAD_AFFINITY = 3;
    private static final int API_ID_SET_THREAD_AFFINITY = 2;
    private static final String BUNDLE_KEY_CORE_LIST = "coreList";
    private static final String BUNDLE_KEY_TID = "tid";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final int REQUEST_MAX_TIME = 10000;
    private static final String TAG = "VBoost[ThreadAffinityFunction]";
    private static int[] sAllCpuIndex;
    private static Handler sHandle;
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<ArrayList<Integer>> sCpuSetLists = new SparseArray<>();
    private static final SparseArray<ArrayMap<Integer, AffinityTimeout>> sRequestLists = new SparseArray<>();

    public ThreadAffinityFunction(int functionId) {
        super(functionId);
        sHandle = VBoostThread.getVBoostHandler();
        if (sHandle != null && init()) {
            VBoostManager.getInstance().registerProcessDiedListeners(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int realSetThreadAffinity(int tid, int[] coreList) {
        if (tid > 0 && coreList != null && coreList.length > 0) {
            try {
                String msg = "realSetThreadAffinity tid:" + tid + " coreList:" + Arrays.toString(coreList);
                VSlog.d(TAG, msg);
                Trace.traceBegin(64L, "VBoost " + msg);
                return JniTool.setThreadAffinity(tid, coreList) == 0 ? 0 : -2;
            } catch (Exception e) {
            } finally {
                Trace.traceEnd(64L);
            }
        }
        return -2;
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "ThreadAffinityFunction";
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public int setBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        Integer permissionCode;
        Integer permissionCode2;
        if (bundle != null && callingPid > 0) {
            switch (apiId) {
                case 1:
                    return registerPermission(callingUid, callingPid, bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                case 2:
                    synchronized (sPermissionMap) {
                        permissionCode = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode == null || permissionCode.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to set thread affinity. callingPid:" + callingPid);
                        return 1;
                    }
                    ProcessInfo pi = VBoostManager.getInstance().getProcessInfoByPid(callingPid);
                    int timeout = bundle.getInt("timeout", -1);
                    int tid = bundle.getInt("tid", -1);
                    int[] coreList = bundle.getIntArray(BUNDLE_KEY_CORE_LIST);
                    if (pi == null || timeout <= 0 || 10000 < timeout || tid <= 0 || coreList == null || coreList.length == 0 || !sCpuSetLists.get(pi.mCgrpGroup - 1, new ArrayList<>()).containsAll((Collection) Arrays.stream(coreList).boxed().collect(Collectors.toList()))) {
                        VSlog.w(TAG, "param err timeout:" + timeout + " tid:" + tid + " coreList:" + (coreList != null ? Arrays.toString(coreList) : "[]") + " callingPid:" + callingPid);
                        return -2;
                    }
                    return setThreadAffinity(callingPid, timeout, tid, coreList);
                case 3:
                    synchronized (sPermissionMap) {
                        permissionCode2 = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode2 != null && permissionCode2.intValue() != 1) {
                        int tid2 = bundle.getInt("tid", -1);
                        if (tid2 <= 0) {
                            VSlog.w(TAG, "param err tid:" + tid2 + " callingPid:" + callingPid);
                            return -2;
                        }
                        return cancelThreadAffinity(callingPid, tid2);
                    }
                    VSlog.w(TAG, "don't have permission to cancel thread affinity. callingPid:" + callingPid);
                    return 1;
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
            pw.println("----------------------------- CpuSetLists -----------------------------");
            pw.println("key0:l-background, key1:background, key2:system-background, key3:h-background, key4:l-foreground, key5:foreground, key6:top-app, key7:restricted");
            pw.println("AllCpuIndex:" + (sAllCpuIndex == null ? "[]" : Arrays.toString(sAllCpuIndex)) + " CpuSetList:" + sCpuSetLists);
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- RequestLists -----------------------------");
            synchronized (sRequestLists) {
                int size = sRequestLists.size();
                for (int i = 0; i < size; i++) {
                    ArrayMap<Integer, AffinityTimeout> map = sRequestLists.get(sRequestLists.keyAt(i));
                    if (map != null) {
                        for (AffinityTimeout affinityTimeout : map.values()) {
                            if (affinityTimeout != null) {
                                pw.println("pid:" + affinityTimeout.mPid + " tid:" + affinityTimeout.mTid + " coreList:" + Arrays.toString(affinityTimeout.mCoreList) + " cpuAllowedList:" + CpuInfoUtils.getCpuAllowedList(affinityTimeout.mPid, affinityTimeout.mTid));
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean init() throws NumberFormatException {
        int cpuNum;
        Bundle bundle = VBoostInjectorImpl.getInstance().getBundle(-1, -1, FunctionManager.FUNCTION_ID_CPU_INFO, 1, null);
        if (bundle != null && (cpuNum = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_CPU_NUM, -1)) > 0) {
            ArrayList<Integer> cpuLists = new ArrayList<>();
            int[] smallCoreList = bundle.getIntArray(CpuInfoFunction.BUNDLE_KEY_SMALL_CORE_LIST);
            if (smallCoreList != null && smallCoreList.length > 0) {
                cpuLists.addAll((Collection) Arrays.stream(smallCoreList).boxed().collect(Collectors.toList()));
            }
            int[] bigCoreList = bundle.getIntArray(CpuInfoFunction.BUNDLE_KEY_BIG_CORE_LIST);
            if (bigCoreList != null && bigCoreList.length > 0) {
                cpuLists.addAll((Collection) Arrays.stream(bigCoreList).boxed().collect(Collectors.toList()));
            }
            int[] superCoreList = bundle.getIntArray(CpuInfoFunction.BUNDLE_KEY_SUPER_CORE_LIST);
            if (superCoreList != null && superCoreList.length > 0) {
                cpuLists.addAll((Collection) Arrays.stream(superCoreList).boxed().collect(Collectors.toList()));
            }
            if (cpuLists.size() == cpuNum) {
                String[] cpuSetList = bundle.getStringArray(CpuInfoFunction.BUNDLE_KEY_CPU_SET_LIST);
                if (cpuSetList != null) {
                    if (cpuSetList.length == 8) {
                        int i = 0;
                        for (int i2 = 8; i < i2; i2 = 8) {
                            try {
                                String[] cpuSet = cpuSetList[i].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                                ArrayList<Integer> list = new ArrayList<>();
                                int length = cpuSet.length;
                                int i3 = 0;
                                while (i3 < length) {
                                    String s = cpuSet[i3];
                                    String[] split = s.split("-");
                                    Bundle bundle2 = bundle;
                                    if (split.length == 2) {
                                        try {
                                            int cpuSetMin = Integer.parseInt(split[0]);
                                            int cpuSetMax = Integer.parseInt(split[1]);
                                            while (cpuSetMin <= cpuSetMax) {
                                                int cpuSetMax2 = cpuSetMax;
                                                if (!list.contains(Integer.valueOf(cpuSetMin))) {
                                                    list.add(Integer.valueOf(cpuSetMin));
                                                }
                                                cpuSetMin++;
                                                cpuSetMax = cpuSetMax2;
                                            }
                                        } catch (Exception e) {
                                            e = e;
                                            sCpuSetLists.clear();
                                            VSlog.e(TAG, "analyze cpuSetList failed!!!", e);
                                            return false;
                                        }
                                    }
                                    i3++;
                                    bundle = bundle2;
                                }
                                Bundle bundle3 = bundle;
                                if (list.size() > 0 && cpuLists.containsAll(list)) {
                                    sCpuSetLists.put(i, list);
                                    i++;
                                    bundle = bundle3;
                                } else {
                                    sCpuSetLists.clear();
                                    return false;
                                }
                            } catch (Exception e2) {
                                e = e2;
                            }
                        }
                        sAllCpuIndex = cpuLists.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray();
                        VSlog.d(TAG, "AllCpuIndex:" + Arrays.toString(sAllCpuIndex) + " CpuSetList:" + sCpuSetLists);
                        return true;
                    }
                }
                return false;
            }
            return false;
        }
        return false;
    }

    private int registerPermission(int callingUid, int callingPid, String pkgName) {
        ProcessInfo pi = VBoostManager.getInstance().getProcessInfoByPid(callingPid);
        if (pi == null || TextUtils.isEmpty(pkgName) || !pkgName.equals(pi.mPkgName)) {
            VSlog.w(TAG, "registerPermission. request pkgName go wrong:" + pkgName + " callingPid:" + callingPid);
            return -2;
        }
        if (sCpuSetLists.size() != 8) {
            return -1;
        }
        synchronized (sPermissionMap) {
            Integer permissionCode = sPermissionMap.get(pkgName);
            if (permissionCode == null) {
                int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_THREAD_AFFINITY);
                sPermissionMap.put(pkgName, Integer.valueOf(code));
                return code;
            }
            return permissionCode.intValue();
        }
    }

    private int setThreadAffinity(int callingPid, int timeout, int tid, int... coreList) {
        AffinityTimeout affinityTimeout;
        if (sCpuSetLists.size() != 8) {
            return -1;
        }
        synchronized (sRequestLists) {
            ArrayMap<Integer, AffinityTimeout> map = sRequestLists.get(callingPid);
            if (map != null && (affinityTimeout = map.get(Integer.valueOf(tid))) != null) {
                sHandle.removeCallbacks(affinityTimeout);
                if (Arrays.equals(coreList, affinityTimeout.mCoreList)) {
                    sHandle.postDelayed(affinityTimeout, timeout);
                    return 0;
                }
                map.remove(Integer.valueOf(tid));
            }
            int requestCode = realSetThreadAffinity(tid, coreList);
            if (requestCode != 0) {
                return -2;
            }
            AffinityTimeout affinityTimeout2 = new AffinityTimeout(callingPid, tid, coreList);
            synchronized (sRequestLists) {
                ArrayMap<Integer, AffinityTimeout> map2 = sRequestLists.get(callingPid);
                if (map2 == null) {
                    map2 = new ArrayMap<>();
                }
                map2.put(Integer.valueOf(tid), affinityTimeout2);
                sRequestLists.put(callingPid, map2);
            }
            sHandle.postDelayed(affinityTimeout2, timeout);
            return requestCode;
        }
    }

    private int cancelThreadAffinity(int callingPid, int tid) {
        synchronized (sRequestLists) {
            ArrayMap<Integer, AffinityTimeout> map = sRequestLists.get(callingPid);
            if (map == null) {
                return 0;
            }
            AffinityTimeout affinityTimeout = map.get(Integer.valueOf(tid));
            if (affinityTimeout == null) {
                return 0;
            }
            sHandle.removeCallbacks(affinityTimeout);
            map.remove(Integer.valueOf(tid));
            if (map.isEmpty()) {
                sRequestLists.remove(callingPid);
            }
            return realSetThreadAffinity(tid, sAllCpuIndex);
        }
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        AffinityTimeout affinityTimeout;
        if (pid > 0) {
            synchronized (sRequestLists) {
                ArrayMap<Integer, AffinityTimeout> map = sRequestLists.get(pid);
                if (map != null) {
                    for (Integer tid : map.keySet()) {
                        if (tid != null && (affinityTimeout = map.get(tid)) != null) {
                            sHandle.removeCallbacks(affinityTimeout);
                        }
                    }
                    sRequestLists.remove(pid);
                }
            }
        }
    }

    private static class AffinityTimeout implements Runnable {
        int[] mCoreList;
        int mPid;
        int mTid;

        public AffinityTimeout(int pid, int tid, int... coreList) {
            this.mCoreList = new int[0];
            this.mPid = pid;
            this.mTid = tid;
            if (coreList != null) {
                this.mCoreList = coreList;
            }
        }

        @Override // java.lang.Runnable
        public void run() {
            VSlog.d(ThreadAffinityFunction.TAG, "AffinityTimeout pid:" + this.mPid + " tid:" + this.mTid);
            ThreadAffinityFunction.realSetThreadAffinity(this.mTid, ThreadAffinityFunction.sAllCpuIndex);
            synchronized (ThreadAffinityFunction.sRequestLists) {
                ArrayMap<Integer, AffinityTimeout> map = (ArrayMap) ThreadAffinityFunction.sRequestLists.get(this.mPid);
                if (map != null) {
                    map.remove(Integer.valueOf(this.mTid));
                    if (map.isEmpty()) {
                        ThreadAffinityFunction.sRequestLists.remove(this.mPid);
                    }
                }
            }
        }
    }
}
