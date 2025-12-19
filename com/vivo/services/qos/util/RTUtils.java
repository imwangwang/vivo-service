package com.vivo.services.qos.util;

import android.os.Bundle;
import android.os.Handler;
import android.os.Process;
import android.os.SystemClock;
import android.os.Trace;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector$$ExternalSyntheticLambda0;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.vboost.VBoostInjectorImpl;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.function.lists.CpuInfoFunction;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RTUtils {
    private static final int MAX_NORMAL_RT_TIME;
    public static final int RT_OPTION_NULL = 0;
    public static final int RT_OPTION_OLD = 1;
    public static final int RT_OPTION_SYSTEM = 2;
    private static final int RT_TYPE_INPUT = 0;
    private static final int RT_TYPE_LAUNCHER = 3;
    public static final int RT_TYPE_LONG = 7;
    public static final int RT_TYPE_LONG_BIG_CORE = 8;
    public static final int RT_TYPE_NORMAL = 5;
    public static final int RT_TYPE_NORMAL_BIG_CORE = 6;
    private static final int RT_TYPE_RENDER = 2;
    private static final int RT_TYPE_SLIDE = 1;
    private static final int RT_TYPE_UI_BOOST = 4;
    public static final boolean SUPPORT_ONLY_OLD_RT;
    public static final boolean SUPPORT_ONLY_SYSTEM_RT;
    private static final String TAG = "PerfQoS[RTUtils]";
    private static final int[] sBigAndSuperCoreList;
    private static final SparseArray<List<Integer>> sLongAffinityList;
    private static final SparseArray<List<Integer>> sNormalAffinityList;
    private static final ThreadRTRequest sOldRTRequest;
    private static final SparseArray<ThreadRTRequest> sRTLongBigCoreLists;
    private static final SparseArray<ThreadRTRequest> sRTLongLists;
    private static final SparseArray<ThreadRTRequest> sRTNormalBigCoreLists;
    private static final SparseArray<ThreadRTRequest> sRTNormalLists;
    private static final Handler sUtilsHandler;
    private static final String OLD_RT_PATH = "/sys/rsc/svp/svp_ui_boost";
    public static final boolean SUPPORT_OLD_RT = new File(OLD_RT_PATH).exists();
    private static final String NEW_RT_PATH = "/sys/rsc/sched_boost";
    public static final boolean SUPPORT_NEW_RT = new File(NEW_RT_PATH).exists();

    static {
        boolean z = false;
        SUPPORT_ONLY_OLD_RT = SUPPORT_OLD_RT && !SUPPORT_NEW_RT;
        if (!SUPPORT_OLD_RT && !SUPPORT_NEW_RT) {
            z = true;
        }
        SUPPORT_ONLY_SYSTEM_RT = z;
        MAX_NORMAL_RT_TIME = (int) Duration.ofSeconds(12L).toMillis();
        sBigAndSuperCoreList = getBigAndSuperCoreList();
        sRTNormalLists = new SparseArray<>();
        sRTNormalBigCoreLists = new SparseArray<>();
        sRTLongLists = new SparseArray<>();
        sRTLongBigCoreLists = new SparseArray<>();
        sOldRTRequest = ThreadRTRequest.obtain(6, -1, -1, 1, null);
        sNormalAffinityList = new SparseArray<>();
        sLongAffinityList = new SparseArray<>();
        sUtilsHandler = new Handler(QoSCoreThread.getInstance().getLooper());
    }

    public static boolean setThreadRT(boolean set, int type, int option, int timeout, int pid, int... tidList) {
        int i;
        if ((option == 0 && !SUPPORT_NEW_RT) || (option == 1 && (SUPPORT_ONLY_SYSTEM_RT || (SUPPORT_ONLY_OLD_RT && type != 6)))) {
            VSlog.w(TAG, "unSupport RT!!! type:" + type + " option:" + option + " supportNewRT:" + SUPPORT_NEW_RT + " supportOldRT:" + SUPPORT_OLD_RT + " pid:" + pid);
            return false;
        }
        if ((type != 5 && type != 6 && type != 7 && type != 8) || ((option != 0 && option != 1 && option != 2) || timeout < 0 || ((type != 7 && type != 8 && (timeout == 0 || MAX_NORMAL_RT_TIME < timeout)) || pid <= 0 || tidList == null || tidList.length == 0))) {
            VSlog.w(TAG, "param err!!! set:" + set + " type:" + type + " option:" + option + " timeout:" + timeout + " pid:" + pid + " tidList:" + (tidList != null ? Arrays.toString(tidList) : ""));
            return false;
        }
        if (SUPPORT_NEW_RT) {
            i = 0;
        } else {
            i = option == 1 ? 1 : 2;
        }
        int realOption = i;
        if (realOption == 1) {
            if (tidList.length > 2 || !Arrays.stream(tidList).boxed().toList().contains(Integer.valueOf(pid))) {
                VSlog.w(TAG, "param err!!! realOption:1 pid:" + pid + " tidList:" + Arrays.toString(tidList));
                return false;
            }
            return setThreadRTOld(set, timeout, pid);
        }
        if (realOption == 2 && sBigAndSuperCoreList.length == 0) {
            VSlog.w(TAG, "unSupport RT!!! type:" + type + " option:2 bigAndSuperCoreList is null!!! pid:" + pid);
            return false;
        }
        return setThreadRTCommon(set, type, realOption, timeout, pid, tidList);
    }

    public static void checkThreadAffinityForCGroup(int pid) {
        if (isRTBigCore(pid)) {
            try {
                try {
                    synchronized (RTUtils.class) {
                        List<Integer> normalList = sNormalAffinityList.get(pid, new ArrayList());
                        List<Integer> longList = sLongAffinityList.get(pid, new ArrayList());
                        List<Integer> tidList = Stream.concat(normalList.stream(), longList.stream()).distinct().toList();
                        String msg = "checkThreadAffinityForCGroup pid:" + pid + " tidList:" + Arrays.toString(tidList.toArray());
                        VSlog.d(TAG, msg);
                        Trace.traceBegin(64L, msg);
                        for (Integer tid : tidList) {
                            if (tid != null) {
                                JniTool.setThreadAffinity(tid.intValue(), sBigAndSuperCoreList);
                            }
                        }
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "checkThreadAffinityForCGroup failed!!!", e);
                }
            } finally {
                Trace.traceEnd(64L);
            }
        }
    }

    public static void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw == null) {
            return;
        }
        try {
            synchronized (RTUtils.class) {
                pw.println("---------------------RTNormalLists---------------------");
                int size = sRTNormalLists.size();
                for (int i = 0; i < size; i++) {
                    ThreadRTRequest request = sRTNormalLists.get(sRTNormalLists.keyAt(i));
                    if (request != null) {
                        pw.println(request);
                    }
                }
                pw.println("---------------------RTNormalBigCoreLists---------------------");
                int size2 = sRTNormalBigCoreLists.size();
                for (int i2 = 0; i2 < size2; i2++) {
                    ThreadRTRequest request2 = sRTNormalBigCoreLists.get(sRTNormalBigCoreLists.keyAt(i2));
                    if (request2 != null) {
                        pw.println(request2);
                    }
                }
                pw.println("---------------------RTLongLists---------------------");
                int size3 = sRTLongLists.size();
                for (int i3 = 0; i3 < size3; i3++) {
                    ThreadRTRequest request3 = sRTLongLists.get(sRTLongLists.keyAt(i3));
                    if (request3 != null) {
                        pw.println(request3);
                    }
                }
                pw.println("---------------------RTLongBigCoreLists---------------------");
                int size4 = sRTLongBigCoreLists.size();
                for (int i4 = 0; i4 < size4; i4++) {
                    ThreadRTRequest request4 = sRTLongBigCoreLists.get(sRTLongBigCoreLists.keyAt(i4));
                    if (request4 != null) {
                        pw.println(request4);
                    }
                }
                pw.println("---------------------OldRTRequest---------------------");
                if (sOldRTRequest.mTid != -1) {
                    pw.println(sOldRTRequest);
                }
            }
        } catch (Exception e) {
        }
    }

    private static boolean isRTBigCore(int pid) {
        boolean z;
        if (sBigAndSuperCoreList.length <= 0) {
            return false;
        }
        synchronized (RTUtils.class) {
            z = sNormalAffinityList.contains(pid) || sLongAffinityList.contains(pid);
        }
        return z;
    }

    private static boolean setThreadRTOld(boolean set, int timeout, int pid) {
        synchronized (RTUtils.class) {
            if (set) {
                if (!Process.isThreadInProcess(pid, pid)) {
                    VSlog.w(TAG, "can't find this pid:" + pid);
                    return false;
                }
                if (sOldRTRequest.mTid != -1 && sOldRTRequest.mTid != pid) {
                    VSlog.d(TAG, "cancel before rt pid:" + sOldRTRequest.mTid);
                    sOldRTRequest.allCancel();
                }
                sOldRTRequest.mTid = pid;
                sOldRTRequest.request(timeout, true);
            } else if (sOldRTRequest.mTid != -1 && sOldRTRequest.mTid == pid) {
                sOldRTRequest.request(timeout, false);
            }
            return true;
        }
    }

    private static boolean setThreadRTCommon(boolean set, int type, int option, int timeout, int pid, int... tidList) {
        synchronized (RTUtils.class) {
            SparseArray<ThreadRTRequest> requestLists = getRequestLists(type);
            if (set) {
                int sameCount = 0;
                for (int tid : tidList) {
                    if (!Process.isThreadInProcess(pid, tid)) {
                        VSlog.w(TAG, "this thread:" + tid + " does not belong to process:" + pid);
                        return false;
                    }
                    if (requestLists.contains(tid)) {
                        sameCount++;
                    }
                }
                if ((requestLists.size() + tidList.length) - sameCount > 8) {
                    VSlog.w(TAG, "too much tidList:" + Arrays.toString(tidList) + " to set rt! on this type:" + type);
                    return false;
                }
            }
            for (int tid2 : tidList) {
                ThreadRTRequest request = requestLists.get(tid2);
                if (set) {
                    if (request == null) {
                        request = ThreadRTRequest.obtain(type, pid, tid2, option, requestLists);
                    }
                    request.request(timeout, true);
                } else if (request != null) {
                    request.request(timeout, false);
                }
            }
            return true;
        }
    }

    private static SparseArray<ThreadRTRequest> getRequestLists(int type) {
        if (type == 5) {
            return sRTNormalLists;
        }
        if (type == 6) {
            return sRTNormalBigCoreLists;
        }
        if (type == 7) {
            return sRTLongLists;
        }
        return sRTLongBigCoreLists;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static SparseArray<List<Integer>> getAffinityLists(int type) {
        if (type == 6) {
            return sNormalAffinityList;
        }
        return sLongAffinityList;
    }

    private static int[] getBigAndSuperCoreList() {
        Bundle bundle = VBoostInjectorImpl.getInstance().getBundle(-1, -1, FunctionManager.FUNCTION_ID_CPU_INFO, 1, null);
        if (bundle != null) {
            int cpuNum = bundle.getInt(CpuInfoFunction.BUNDLE_KEY_CPU_NUM, -1);
            if (cpuNum > 0) {
                ArrayList<Integer> cpuLists = new ArrayList<>();
                int[] bigCoreList = bundle.getIntArray(CpuInfoFunction.BUNDLE_KEY_BIG_CORE_LIST);
                if (bigCoreList != null && bigCoreList.length > 0) {
                    cpuLists.addAll(Arrays.stream(bigCoreList).boxed().toList());
                }
                int[] superCoreList = bundle.getIntArray(CpuInfoFunction.BUNDLE_KEY_SUPER_CORE_LIST);
                if (superCoreList != null && superCoreList.length > 0) {
                    cpuLists.addAll(Arrays.stream(superCoreList).boxed().toList());
                }
                if (!cpuLists.isEmpty()) {
                    return cpuLists.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray();
                }
            }
        }
        return new int[0];
    }

    private static class ThreadRTRequest implements Runnable {
        private static final int MAX_POOL_SIZE = 9;
        private static ThreadRTRequest sPool;
        private static int sPoolSize = 0;
        private int mOption;
        private int mPid;
        private SparseArray<ThreadRTRequest> mRequestLists;
        private int mTid;
        private int mType;
        private ThreadRTRequest next;
        private final SparseArray<List<Long>> mTimeoutLists = new SparseArray<>();
        private long mLastRequestTime = -1;

        public ThreadRTRequest(int type, int pid, int tid, int option, SparseArray<ThreadRTRequest> requestLists) {
            this.mType = type;
            this.mPid = pid;
            this.mTid = tid;
            this.mOption = option;
            this.mRequestLists = requestLists;
        }

        public static ThreadRTRequest obtain(int type, int pid, int tid, int option, SparseArray<ThreadRTRequest> requestLists) {
            if (sPool != null) {
                ThreadRTRequest request = sPool;
                sPool = request.next;
                request.next = null;
                request.mType = type;
                request.mPid = pid;
                request.mTid = tid;
                request.mOption = option;
                request.mRequestLists = requestLists;
                request.mLastRequestTime = -1L;
                sPoolSize--;
                return request;
            }
            return new ThreadRTRequest(type, pid, tid, option, requestLists);
        }

        private void recycle() {
            this.mTimeoutLists.clear();
            this.mType = -1;
            this.mPid = -1;
            this.mTid = -1;
            this.mOption = -1;
            this.mRequestLists = null;
            this.mLastRequestTime = -1L;
            if (sPoolSize < 9) {
                this.next = sPool;
                sPool = this;
                sPoolSize++;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void request(int timeout, boolean set) {
            long targetTime;
            if (!set) {
                if (timeout != 0) {
                    targetTime = calculateTargetTime(-1L, timeout, false);
                } else {
                    targetTime = 0;
                }
                if (targetTime == 0 || targetTime <= SystemClock.uptimeMillis()) {
                    allCancel();
                    return;
                } else {
                    RTUtils.sUtilsHandler.removeCallbacks(this);
                    RTUtils.sUtilsHandler.postAtTime(this, targetTime);
                    return;
                }
            }
            long requestTime = SystemClock.uptimeMillis();
            if (this.mLastRequestTime == -1) {
                realSetThreadRT(true);
                this.mLastRequestTime = requestTime;
                if (this.mRequestLists != null) {
                    this.mRequestLists.put(this.mTid, this);
                }
            } else {
                RTUtils.sUtilsHandler.removeCallbacks(this);
            }
            if (timeout != 0) {
                RTUtils.sUtilsHandler.postAtTime(this, calculateTargetTime(requestTime, timeout, true));
            }
        }

        private long calculateTargetTime(long requestTime, int timeout, boolean set) {
            int listSize;
            List<Long> requestTimeList = this.mTimeoutLists.get(timeout);
            if (set) {
                if (requestTimeList == null) {
                    this.mTimeoutLists.put(timeout, new ArrayList(List.of(Long.valueOf(requestTime))));
                } else {
                    requestTimeList.add(Long.valueOf(requestTime));
                }
            } else if (requestTimeList != null) {
                if (!requestTimeList.isEmpty()) {
                    requestTimeList.removeFirst();
                }
                if (requestTimeList.isEmpty()) {
                    this.mTimeoutLists.remove(timeout);
                }
            }
            long maxTargetTime = -1;
            int size = this.mTimeoutLists.size();
            for (int i = 0; i < size; i++) {
                int delayMillis = this.mTimeoutLists.keyAt(i);
                List<Long> list = this.mTimeoutLists.get(delayMillis);
                if (list != null && (listSize = list.size()) > 0) {
                    long targetTime = delayMillis + list.get(listSize - 1).longValue();
                    if (maxTargetTime < targetTime) {
                        maxTargetTime = targetTime;
                    }
                }
            }
            if (maxTargetTime != -1 && this.mLastRequestTime != -1 && maxTargetTime - this.mLastRequestTime > RTUtils.MAX_NORMAL_RT_TIME) {
                VSlog.d(RTUtils.TAG, "reset rt tid:" + this.mTid);
                realSetThreadRT(false);
                realSetThreadRT(true);
                this.mLastRequestTime = requestTime;
            }
            return Math.max(maxTargetTime, 0L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void allCancel() {
            RTUtils.sUtilsHandler.removeCallbacks(this);
            realSetThreadRT(false);
            if (this.mOption != 1) {
                if (this.mRequestLists != null) {
                    this.mRequestLists.remove(this.mTid);
                }
                recycle();
            } else {
                this.mTimeoutLists.clear();
                this.mTid = -1;
                this.mLastRequestTime = -1L;
            }
        }

        private void realSetThreadRT(boolean set) {
            if (this.mTid <= 0) {
                return;
            }
            try {
                String msg = "realSetThreadRT type:" + this.mType + " option:" + this.mOption + " tid:" + this.mTid + " set:" + set + " supportOldRT:" + RTUtils.SUPPORT_OLD_RT + " supportNewRT:" + RTUtils.SUPPORT_NEW_RT + " bigAndSuperCoreList:" + Arrays.toString(RTUtils.sBigAndSuperCoreList);
                if (QoSConfigManager.DEBUG) {
                    VSlog.d(RTUtils.TAG, msg);
                }
                Trace.traceBegin(64L, msg);
                if (this.mOption == 0) {
                    JniTool.writeFile(RTUtils.NEW_RT_PATH, String.format(Locale.US, "%d %d %d", Integer.valueOf(this.mType), Integer.valueOf(this.mTid), Integer.valueOf(set ? 1 : 0)));
                } else if (this.mOption == 1) {
                    JniTool.writeFile(RTUtils.OLD_RT_PATH, Integer.toString((this.mTid * 2) + (set ? 1 : 0)));
                } else if (this.mOption == 2) {
                    if (set) {
                        if ((this.mType == 6 || this.mType == 8) && RTUtils.sBigAndSuperCoreList.length > 0) {
                            JniTool.setThreadAffinity(this.mTid, RTUtils.sBigAndSuperCoreList);
                            SparseArray<List<Integer>> affinityLists = RTUtils.getAffinityLists(this.mType);
                            List<Integer> tidList = affinityLists.get(this.mPid);
                            if (tidList == null) {
                                affinityLists.put(this.mPid, new ArrayList<>(List.of(Integer.valueOf(this.mTid))));
                            } else if (!tidList.contains(Integer.valueOf(this.mTid))) {
                                tidList.add(Integer.valueOf(this.mTid));
                            }
                        }
                        Process.setThreadScheduler(this.mTid, 1073741825, 1);
                    } else {
                        Process.setThreadScheduler(this.mTid, 0, 0);
                        if ((this.mType == 6 || this.mType == 8) && RTUtils.sBigAndSuperCoreList.length > 0) {
                            JniTool.setThreadAffinity(this.mTid, new int[]{0, 1, 2, 3, 4, 5, 6, 7});
                            SparseArray<List<Integer>> affinityLists2 = RTUtils.getAffinityLists(this.mType);
                            List<Integer> tidList2 = affinityLists2.get(this.mPid);
                            if (tidList2 != null && tidList2.contains(Integer.valueOf(this.mTid))) {
                                tidList2.remove(Integer.valueOf(this.mTid));
                                if (tidList2.isEmpty()) {
                                    affinityLists2.remove(this.mPid);
                                }
                            }
                        }
                        if (RTUtils.sOldRTRequest.mTid == this.mTid) {
                            JniTool.writeFile(RTUtils.OLD_RT_PATH, Integer.toString((this.mTid * 2) + 1));
                        }
                    }
                }
            } catch (Exception e) {
            } catch (Throwable th) {
                Trace.traceEnd(64L);
                throw th;
            }
            Trace.traceEnd(64L);
        }

        @Override // java.lang.Runnable
        public void run() {
            synchronized (RTUtils.class) {
                if (this.mType != -1 && this.mOption != -1 && this.mTid != -1 && this.mLastRequestTime != -1) {
                    VSlog.d(RTUtils.TAG, "timeout tid:" + this.mTid + " type:" + this.mType + " option:" + this.mOption + " laseRequestTime:" + this.mLastRequestTime);
                    allCancel();
                }
            }
        }

        public String toString() {
            return "ThreadRTRequest{TimeoutLists=" + this.mTimeoutLists + ", Type=" + this.mType + ", Pid=" + this.mPid + ", Tid=" + this.mTid + ", Option=" + this.mOption + ", LastRequestTime=" + this.mLastRequestTime + '}';
        }
    }
}
