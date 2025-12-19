package com.vivo.services.vboost.function.lists;

import android.os.Bundle;
import android.os.Handler;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.server.ThreadPriorityBooster;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.VBoostThread;
import com.vivo.services.vboost.config.VBoostConfigManager;
import com.vivo.services.vboost.function.BaseFunction;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.utils.CpuInfoUtils;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ThreadPriorityFunction extends BaseFunction implements VBoostManager.IProcessDied {
    private static final int API_ID_CANCEL_THREAD_PRIORITY = 3;
    private static final int API_ID_SET_THREAD_PRIORITY = 2;
    private static final String BUNDLE_KEY_LEVEL = "level";
    private static final String BUNDLE_KEY_TID = "tid";
    private static final String BUNDLE_KEY_TIMEOUT = "timeout";
    private static final String BUNDLE_KEY_TYPE = "type";
    private static final int QOS_VALUE1 = 64;
    private static final int QOS_VALUE2 = 16;
    private static final int QOS_VALUE3 = 32;
    private static final int QOS_VALUE4 = 1;
    private static final int QOS_VALUE6 = 4;
    private static final int REQUEST_MAX_TIME = 10000;
    private static final int SVP_VALUE0 = 0;
    private static final int SVP_VALUE1 = 1;
    private static final int SVP_VALUE2 = 4;
    private static final String TAG = "VBoost[ThreadPriorityFunction]";
    private static Handler sHandle;
    public static final String RSC_SVP_PATH = "/sys/rsc/rsc_svp";
    private static final boolean SUPPORT_SVP = new File(RSC_SVP_PATH).exists();
    private static final ArrayMap<String, Integer> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<ArrayMap<Integer, ThreadPriorityTimeout>> sRequestLists = new SparseArray<>();

    public ThreadPriorityFunction(int functionId) {
        super(functionId);
        sHandle = VBoostThread.getVBoostHandler();
        VBoostManager.getInstance().registerProcessDiedListeners(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int realSetThreadPriority(int timeout, int pid, int tid, int level, int type, boolean enable) {
        int result;
        if (timeout <= 0 || pid <= 0 || tid <= 0 || 1 > level || level > 8 || type < 0 || type > 2) {
            return -2;
        }
        String msg = "realSetThreadPriority tid:" + tid + " level:" + level + " type:" + type + " enable:" + enable;
        VSlog.d(TAG, msg);
        Trace.traceBegin(64L, "VBoost " + msg);
        if (level == 7) {
            ThreadPriorityBooster.setSvpThread(tid, type + 1, enable);
            result = 0;
        } else if (level == 8) {
            result = QoSInjectorImpl.getInstance().setThreadRT(enable, 5, 2, timeout, pid, tid) ? 0 : -2;
        } else {
            int result2 = getQoSFromLevel(level);
            result = setThreadQoS(tid, result2, enable);
        }
        Trace.traceEnd(64L);
        return result;
    }

    private static int setThreadQoS(int tid, int qos, boolean enable) {
        if (!QoSInjectorImpl.getInstance().supportQoS() || tid <= 0) {
            return -2;
        }
        if (qos == 64 || qos == 16 || qos == 32 || qos == 1 || qos == 4) {
            try {
                QoSInjectorImpl.getInstance().setThreadQoS(tid, qos, enable);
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
            case 5:
            default:
                return 0;
            case 6:
                return 4;
        }
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public String getFunctionName() {
        return "ThreadPriorityFunction";
    }

    @Override // com.vivo.services.vboost.function.BaseFunction
    public int setBundle(int callingUid, int callingPid, int apiId, Bundle bundle) {
        Integer permissionCode;
        ProcessInfo processInfo;
        int renderThreadTid;
        Integer permissionCode2;
        if (bundle != null && callingPid > 0) {
            switch (apiId) {
                case 1:
                    return registerPermission(callingUid, callingPid, bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                case 2:
                    synchronized (sPermissionMap) {
                        permissionCode = sPermissionMap.get(bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                    }
                    if (permissionCode != null && permissionCode.intValue() != 1) {
                        int timeout = bundle.getInt("timeout", -1);
                        int tid = bundle.getInt("tid", -1);
                        int level = bundle.getInt(BUNDLE_KEY_LEVEL, -1);
                        int type = bundle.getInt("type", -1);
                        if (timeout <= 0 || 10000 < timeout || tid <= 0 || level < 1 || 8 < level || type < 0 || 2 < type) {
                            VSlog.w(TAG, "param err timeout:" + timeout + " tid:" + tid + " level:" + level + " type:" + type + " callingPid:" + callingPid);
                            return -2;
                        }
                        if ((permissionCode.intValue() == 3 && level < 7) || ((permissionCode.intValue() == 4 && level == 7) || (permissionCode.intValue() == 5 && level == 8))) {
                            VSlog.w(TAG, "don't have permission to set thread priority. level:" + level + " callingPid:" + callingPid);
                            return 1;
                        }
                        if (level == 8 && (tid == callingPid || (processInfo = AppManager.getInstance().getProcessInfo(callingPid)) == null || (renderThreadTid = processInfo.mParent.getRenderThreadTid()) < 0 || tid == renderThreadTid)) {
                            VSlog.w(TAG, "not allow to set UIThread or RenderThread RT tid:" + tid + " callingPid:" + callingPid);
                            return -2;
                        }
                        return setThreadPriority(callingPid, timeout, tid, level, type);
                    }
                    VSlog.w(TAG, "don't have permission to set thread priority. callingPid:" + callingPid);
                    return 1;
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
                        return cancelThreadPriority(callingPid, tid2);
                    }
                    VSlog.w(TAG, "don't have permission to cancel thread priority. callingPid:" + callingPid);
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
            pw.println("----------------------------- InitInfo -----------------------------");
            pw.println("support thread QoS:" + QoSInjectorImpl.getInstance().supportQoS() + "; support thread SVP:" + SUPPORT_SVP);
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- RequestLists -----------------------------");
            synchronized (sRequestLists) {
                int size = sRequestLists.size();
                for (int i = 0; i < size; i++) {
                    ArrayMap<Integer, ThreadPriorityTimeout> map = sRequestLists.get(sRequestLists.keyAt(i));
                    if (map != null) {
                        for (ThreadPriorityTimeout timeout : map.values()) {
                            if (timeout != null) {
                                if (timeout.mLevel == 8) {
                                    pw.println("pid:" + timeout.mPid + " tid:" + timeout.mTid + " level:" + timeout.mLevel + " type:" + timeout.mType + " isRT");
                                } else {
                                    pw.println("pid:" + timeout.mPid + " tid:" + timeout.mTid + " level:" + timeout.mLevel + " type:" + timeout.mType + (timeout.mLevel != 7 ? " realQoS:" + QoSInjectorImpl.getInstance().getQoSForTid(timeout.mTid) : " realSVP:[" + CpuInfoUtils.getThreadSVPResult(timeout.mPid, timeout.mTid) + "]"));
                                }
                            }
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
        synchronized (sPermissionMap) {
            Integer permissionCode = sPermissionMap.get(pkgName);
            if (permissionCode == null) {
                int code = VBoostConfigManager.getPermission(pkgName, FunctionManager.FUNCTION_ID_THREAD_PRIORITY);
                if (code == 2) {
                    if (!QoSInjectorImpl.getInstance().supportQoS()) {
                        code = 3;
                    } else if (!SUPPORT_SVP) {
                        code = 4;
                    }
                } else if (code == 3) {
                    if (!SUPPORT_SVP) {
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

    private int setThreadPriority(int callingPid, int timeout, int tid, int level, int type) {
        ThreadPriorityTimeout timeoutTask;
        synchronized (sRequestLists) {
            ArrayMap<Integer, ThreadPriorityTimeout> map = sRequestLists.get(callingPid);
            if (map == null) {
                timeoutTask = null;
            } else {
                ThreadPriorityTimeout timeoutTask2 = map.get(Integer.valueOf(tid));
                if (timeoutTask2 != null) {
                    sHandle.removeCallbacks(timeoutTask2);
                    if ((level == 7 && type != timeoutTask2.mType) || level != timeoutTask2.mLevel) {
                        realSetThreadPriority(timeoutTask2.mTimeout, timeoutTask2.mPid, timeoutTask2.mTid, timeoutTask2.mLevel, timeoutTask2.mType, false);
                        map.remove(Integer.valueOf(tid));
                        if (map.isEmpty()) {
                            sRequestLists.remove(callingPid);
                        }
                    } else if (level != 8) {
                        timeoutTask2.mTimeout = timeout;
                        sHandle.postDelayed(timeoutTask2, timeout);
                        return 0;
                    }
                }
                timeoutTask = timeoutTask2;
            }
            int requestCode = realSetThreadPriority(timeout, callingPid, tid, level, type, true);
            if (requestCode != 0) {
                return -2;
            }
            if (timeoutTask == null) {
                timeoutTask = new ThreadPriorityTimeout(timeout, callingPid, tid, level, type);
            } else {
                timeoutTask.mTimeout = timeout;
                timeoutTask.mLevel = level;
                timeoutTask.mType = type;
            }
            if (map == null) {
                map = new ArrayMap<>();
            }
            map.put(Integer.valueOf(tid), timeoutTask);
            sRequestLists.put(callingPid, map);
            sHandle.postDelayed(timeoutTask, timeout);
            return requestCode;
        }
    }

    private int cancelThreadPriority(int callingPid, int tid) {
        synchronized (sRequestLists) {
            ArrayMap<Integer, ThreadPriorityTimeout> map = sRequestLists.get(callingPid);
            if (map == null) {
                return 0;
            }
            ThreadPriorityTimeout timeout = map.get(Integer.valueOf(tid));
            if (timeout == null) {
                return 0;
            }
            sHandle.removeCallbacks(timeout);
            map.remove(Integer.valueOf(tid));
            if (map.isEmpty()) {
                sRequestLists.remove(callingPid);
            }
            return realSetThreadPriority(timeout.mTimeout, timeout.mPid, timeout.mTid, timeout.mLevel, timeout.mType, false);
        }
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        ThreadPriorityTimeout timeout;
        if (pid > 0) {
            synchronized (sRequestLists) {
                ArrayMap<Integer, ThreadPriorityTimeout> map = sRequestLists.get(pid);
                if (map != null) {
                    for (Integer tid : map.keySet()) {
                        if (tid != null && (timeout = map.get(tid)) != null) {
                            sHandle.removeCallbacks(timeout);
                            realSetThreadPriority(timeout.mTimeout, timeout.mPid, timeout.mTid, timeout.mLevel, timeout.mType, false);
                        }
                    }
                    sRequestLists.remove(pid);
                }
            }
        }
    }

    private static class ThreadPriorityTimeout implements Runnable {
        int mLevel;
        int mPid;
        int mTid;
        int mTimeout;
        int mType;

        public ThreadPriorityTimeout(int timeout, int pid, int tid, int level, int type) {
            this.mTimeout = timeout;
            this.mPid = pid;
            this.mTid = tid;
            this.mLevel = level;
            this.mType = type;
        }

        @Override // java.lang.Runnable
        public void run() {
            synchronized (ThreadPriorityFunction.sRequestLists) {
                VSlog.d(ThreadPriorityFunction.TAG, "ThreadPriorityTimeout pid:" + this.mPid + " tid:" + this.mTid);
                ThreadPriorityFunction.realSetThreadPriority(this.mTimeout, this.mPid, this.mTid, this.mLevel, this.mType, false);
                ArrayMap<Integer, ThreadPriorityTimeout> map = (ArrayMap) ThreadPriorityFunction.sRequestLists.get(this.mPid);
                if (map != null) {
                    map.remove(Integer.valueOf(this.mTid));
                    if (map.isEmpty()) {
                        ThreadPriorityFunction.sRequestLists.remove(this.mPid);
                    }
                }
            }
        }
    }
}
