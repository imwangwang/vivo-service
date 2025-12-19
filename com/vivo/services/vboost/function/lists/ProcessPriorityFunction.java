package com.vivo.services.vboost.function.lists;

import android.os.Bundle;
import android.os.Handler;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.VBoostThread;
import com.vivo.services.vboost.config.VBoostConfigManager;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.function.FunctionManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ProcessPriorityFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_PROCESS_PRIORITY = 3;
    private static final int API_ID_SET_PROCESS_PRIORITY = 2;
    private static final String BUNDLE_KEY_LEVEL = "level";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final int QOS_VALUE1 = 64;
    private static final int QOS_VALUE2 = 16;
    private static final int QOS_VALUE3 = 32;
    private static final int QOS_VALUE4 = 1;
    private static final int QOS_VALUE6 = 4;
    private static final int REQUEST_MAX_TIME = 10000;
    private static final String TAG = "VBoost[ProcessPriorityFunction]";
    private static Handler sHandle;
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<ProcessPriorityTimeout> sRequestLists = new SparseArray<>();

    public ProcessPriorityFunction(int functionId) {
        super(functionId);
        sHandle = VBoostThread.getVBoostHandler();
        if (QoSInjectorImpl.getInstance().supportQoS()) {
            VBoostManager.getInstance().registerProcessDiedListeners(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int realSetProcessPriority(int timeout, int pid, int level, boolean enable) {
        int result;
        if (pid > 0 && 1 <= level && level <= 7) {
            String msg = "realSetProcessPriority pid:" + pid + " level:" + level + " enable:" + enable;
            VSlog.d(TAG, msg);
            Trace.traceBegin(64L, "VBoost " + msg);
            if (level == 7) {
                result = setProcessUIBoost(timeout, pid, enable);
            } else {
                int result2 = getQoSFromLevel(level);
                result = setProcessQoS(pid, result2, enable);
            }
            Trace.traceEnd(64L);
            return result;
        }
        return -2;
    }

    private static int setProcessQoS(int pid, int qos, boolean enable) {
        if (!QoSInjectorImpl.getInstance().supportQoS() || pid <= 0) {
            return -2;
        }
        if (qos == 64 || qos == 16 || qos == 32 || qos == 1) {
            try {
                QoSInjectorImpl.getInstance().setProcessQoS(pid, qos, enable);
                return 0;
            } catch (Exception e) {
                return -2;
            }
        }
        return -2;
    }

    private static int getQoSFromLevel(int level) {
        switch (level) {
            case 1:
                return 64;
            case 2:
                return 16;
            case 3:
                return 32;
            case 4:
                return 1;
            default:
                return 0;
        }
    }

    private static int setProcessUIBoost(int timeout, int pid, boolean enable) {
        int[] tidList;
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        int renderThreadTid = processInfo != null ? processInfo.mParent.getRenderThreadTid() : -1;
        if (renderThreadTid > 0) {
            tidList = new int[]{pid, renderThreadTid};
        } else {
            tidList = new int[]{pid};
        }
        if (QoSInjectorImpl.getInstance().setThreadRT(enable, 6, 1, timeout, pid, tidList)) {
            return 0;
        }
        return -2;
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "ProcessPriorityFunction";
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
                        VSlog.w(TAG, "don't have permission to set process priority. callingPid:" + callingPid);
                        return 1;
                    }
                    int timeout = bundle.getInt("timeout", -1);
                    int level = bundle.getInt(BUNDLE_KEY_LEVEL, -1);
                    if (timeout <= 0 || 10000 < timeout || level < 1 || 7 < level) {
                        VSlog.w(TAG, "param err timeout:" + timeout + " level:" + level + " callingPid:" + callingPid);
                        return -2;
                    }
                    if ((permissionCode.intValue() == 3 && level != 7) || (permissionCode.intValue() == 4 && level == 7)) {
                        VSlog.w(TAG, "don't have permission to set process priority. level:" + level + " callingPid:" + callingPid);
                        return 1;
                    }
                    return setProcessPriority(callingPid, timeout, level);
                case 3:
                    synchronized (sPermissionMap) {
                        permissionCode2 = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode2 == null || permissionCode2.intValue() == 1) {
                        VSlog.w(TAG, "don't have permission to cancel process priority. callingPid:" + callingPid);
                        return 1;
                    }
                    return cancelProcessPriority(callingPid);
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
            pw.println("support process QoS:" + QoSInjectorImpl.getInstance().supportQoS() + "; support process UIBoost:" + (!RTUtils.SUPPORT_ONLY_SYSTEM_RT));
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- RequestLists ------------------------------");
            synchronized (sRequestLists) {
                int size = sRequestLists.size();
                for (int i = 0; i < size; i++) {
                    ProcessPriorityTimeout timeoutTask = sRequestLists.get(sRequestLists.keyAt(i));
                    if (timeoutTask != null) {
                        if (timeoutTask.mLevel == 7) {
                            pw.println("pid:" + timeoutTask.mPid + " level:" + timeoutTask.mLevel);
                        } else {
                            pw.println("pid:" + timeoutTask.mPid + " level:" + timeoutTask.mLevel + " realQoS:" + QoSInjectorImpl.getInstance().getQoSForTid(timeoutTask.mPid));
                        }
                    }
                }
            }
        }
    }

    private int registerPermission(int callingUid, int callingPid, String pkgName) {
        ProcessInfo pi = VBoostManager.getInstance().getProcessInfoByPid(callingPid);
        if (pi == null || TextUtils.isEmpty(pkgName) || !pkgName.equals(pi.mPkgName)) {
            VSlog.w(TAG, "registerPermission. request pkgName go wrong:" + pkgName + " callingPid:" + callingPid);
            return -2;
        }
        if (!QoSInjectorImpl.getInstance().supportQoS() && RTUtils.SUPPORT_ONLY_SYSTEM_RT) {
            return -1;
        }
        synchronized (sPermissionMap) {
            Integer permissionCode = sPermissionMap.get(pkgName);
            if (permissionCode == null) {
                int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_PROCESS_PRIORITY);
                if (code == 2) {
                    if (!QoSInjectorImpl.getInstance().supportQoS()) {
                        code = 3;
                    } else if (RTUtils.SUPPORT_ONLY_SYSTEM_RT) {
                        code = 4;
                    }
                } else if (code == 3) {
                    if (RTUtils.SUPPORT_ONLY_SYSTEM_RT) {
                        code = 1;
                    }
                } else if (code == 4 && !QoSInjectorImpl.getInstance().supportQoS()) {
                    code = 1;
                }
                sPermissionMap.put(pkgName, Integer.valueOf(code));
                return code;
            }
            return permissionCode.intValue();
        }
    }

    private int setProcessPriority(int callingPid, int timeout, int level) {
        synchronized (sRequestLists) {
            ProcessPriorityTimeout timeoutTask = sRequestLists.get(callingPid);
            if (timeoutTask != null) {
                sHandle.removeCallbacks(timeoutTask);
                if (level != timeoutTask.mLevel) {
                    realSetProcessPriority(timeoutTask.mTimeout, timeoutTask.mPid, timeoutTask.mLevel, false);
                    sRequestLists.remove(callingPid);
                } else if (level != 7) {
                    timeoutTask.mTimeout = timeout;
                    sHandle.postDelayed(timeoutTask, timeout);
                    return 0;
                }
            }
            int requestCode = realSetProcessPriority(timeout, callingPid, level, true);
            if (requestCode != 0) {
                return -2;
            }
            if (timeoutTask == null) {
                timeoutTask = new ProcessPriorityTimeout(timeout, callingPid, level);
            } else {
                timeoutTask.mTimeout = timeout;
                timeoutTask.mLevel = level;
            }
            sRequestLists.put(callingPid, timeoutTask);
            sHandle.postDelayed(timeoutTask, timeout);
            return requestCode;
        }
    }

    private int cancelProcessPriority(int callingPid) {
        synchronized (sRequestLists) {
            ProcessPriorityTimeout timeoutTask = sRequestLists.get(callingPid);
            if (timeoutTask == null) {
                return 0;
            }
            sHandle.removeCallbacks(timeoutTask);
            sRequestLists.remove(callingPid);
            return realSetProcessPriority(timeoutTask.mTimeout, timeoutTask.mPid, timeoutTask.mLevel, false);
        }
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        if (pid > 0) {
            cancelProcessPriority(pid);
        }
    }

    private static class ProcessPriorityTimeout implements Runnable {
        int mLevel;
        int mPid;
        int mTimeout;

        public ProcessPriorityTimeout(int timeout, int pid, int level) {
            this.mTimeout = timeout;
            this.mPid = pid;
            this.mLevel = level;
        }

        @Override // java.lang.Runnable
        public void run() {
            synchronized (ProcessPriorityFunction.sRequestLists) {
                VSlog.d(ProcessPriorityFunction.TAG, "ProcessPriorityTimeout pid:" + this.mPid);
                ProcessPriorityFunction.realSetProcessPriority(this.mTimeout, this.mPid, this.mLevel, false);
                ProcessPriorityFunction.sRequestLists.remove(this.mPid);
            }
        }
    }
}
