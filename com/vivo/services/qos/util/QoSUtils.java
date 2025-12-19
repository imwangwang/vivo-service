package com.vivo.services.qos.util;

import android.os.Trace;
import android.text.TextUtils;
import android.util.SparseArray;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.rms.util.JniTool;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Locale;
import libcore.io.IoUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSUtils {
    private static final int QOS_VALUE_LENGTH = 6;
    private static final String RSC_KSWAPD_PATH = "sys/rsc/svp/kswapd_affinity_limit";
    private static final boolean SUPPORT_RSC_RESUME_CPUS;
    private static final String TAG = "PerfQoS[QoSUtils]";
    private static final SparseArray<RefCount> sQoSProcessRefs;
    private static final Object sQosLock;
    private static volatile int sSceneCount;
    public static final boolean SUPPORT_QOS = new File(QoSConstants.SET_QOS_PATH).exists();
    public static final boolean SUPPORT_RSC_DEPLIST = new File(QoSConstants.RSC_DEP_LIST_ENABLE).exists();
    public static final boolean SUPPORT_GPU_PRIO = new File(QoSConstants.GPU_PRIO_PATH).exists();
    private static final boolean SUPPORT_QOS_BIG_DATA_SWITCH = new File(QoSConstants.QOS_BIG_DATA_SWITCH_PATH).exists();
    private static final boolean SUPPORT_RSC_UX_STATE = new File(QoSConstants.QOS_RSC_UX_STATE).exists();

    static {
        SUPPORT_RSC_RESUME_CPUS = "SM8650".equals(DeviceUtils.getPlatform()) && new File(QoSConstants.RSC_RESUME_CPUS).exists();
        sQosLock = new Object();
        sQoSProcessRefs = new SparseArray<>();
        sSceneCount = 0;
    }

    public static synchronized int getQoSForTid(int tid) {
        FileWriter fileWriter;
        if (!SUPPORT_QOS || tid <= 0) {
            return -1;
        }
        BufferedReader bufferedReader = null;
        try {
            try {
                try {
                    fileWriter = new FileWriter(QoSConstants.GET_QOS_PATH);
                } catch (Exception e) {
                    VSlog.e(TAG, "getQoSForTid failed!!!", e);
                    if (0 != 0) {
                        bufferedReader.close();
                    }
                }
                try {
                    fileWriter.write(String.valueOf(tid));
                    fileWriter.flush();
                    BufferedReader bufferedReader2 = new BufferedReader(new FileReader(QoSConstants.GET_QOS_PATH));
                    String line = null;
                    while (true) {
                        String temp = bufferedReader2.readLine();
                        if (temp == null) {
                            break;
                        }
                        line = temp;
                    }
                    if (!TextUtils.isEmpty(line)) {
                        String[] values = line.trim().split(" ");
                        if (values.length > 0) {
                            String qosStr = null;
                            for (String value : values) {
                                if (!TextUtils.isEmpty(value) && !value.isBlank()) {
                                    qosStr = value;
                                }
                            }
                            if (!TextUtils.isEmpty(qosStr)) {
                                int i = Integer.parseInt(qosStr);
                                fileWriter.close();
                                try {
                                    bufferedReader2.close();
                                } catch (Exception e2) {
                                }
                                return i;
                            }
                        }
                    }
                    fileWriter.close();
                    bufferedReader2.close();
                } catch (Throwable th) {
                    try {
                        fileWriter.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Exception e3) {
            }
            return -1;
        } catch (Throwable th3) {
            if (0 != 0) {
                try {
                    bufferedReader.close();
                } catch (Exception e4) {
                }
            }
            throw th3;
        }
    }

    public static synchronized void setEnableQoS(boolean enable) {
        if (!SUPPORT_QOS) {
            VSlog.w(TAG, "setEnableQoS failed! unSupport QoS!");
            return;
        }
        String param = enable ? "1" : "0";
        VSlog.i(TAG, "setEnableQoS param:" + param);
        JniTool.writeFile(QoSConstants.QOS_ENABLE_PATH, param);
    }

    public static synchronized void enableRscDepList(boolean enable) {
        if (SUPPORT_RSC_DEPLIST && QoSConfigManager.sRscDepListSupport) {
            String param = enable ? "1" : "0";
            VSlog.i(TAG, " enableRscDepList param " + param);
            JniTool.writeFile(QoSConstants.RSC_DEP_LIST_ENABLE, param);
            return;
        }
        VSlog.w(TAG, "enableRscDepList failed! unSupport RscDepList!");
    }

    /* JADX WARN: Removed duplicated region for block: B:47:0x0091 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static synchronized void setQoSNative(int r8, int r9, int r10, int r11) {
        /*
            java.lang.Class<com.vivo.services.qos.util.QoSUtils> r0 = com.vivo.services.qos.util.QoSUtils.class
            monitor-enter(r0)
            boolean r1 = com.vivo.services.qos.util.QoSUtils.SUPPORT_QOS     // Catch: java.lang.Throwable -> L9c
            if (r1 == 0) goto L9a
            if (r8 <= 0) goto L9a
            int r1 = getQoSTask(r9)     // Catch: java.lang.Throwable -> L9c
            if (r1 > 0) goto L11
            goto L9a
        L11:
            r1 = 1
            if (r10 == 0) goto L16
            if (r10 != r1) goto L1a
        L16:
            if (r11 == 0) goto L1c
            if (r11 == r1) goto L1c
        L1a:
            monitor-exit(r0)
            return
        L1c:
            java.util.Locale r2 = java.util.Locale.US     // Catch: java.lang.Throwable -> L9c
            java.lang.String r3 = "%d %d %d %d"
            java.lang.Integer r4 = java.lang.Integer.valueOf(r8)     // Catch: java.lang.Throwable -> L9c
            java.lang.Integer r5 = java.lang.Integer.valueOf(r9)     // Catch: java.lang.Throwable -> L9c
            java.lang.Integer r6 = java.lang.Integer.valueOf(r10)     // Catch: java.lang.Throwable -> L9c
            java.lang.Integer r7 = java.lang.Integer.valueOf(r11)     // Catch: java.lang.Throwable -> L9c
            java.lang.Object[] r4 = new java.lang.Object[]{r4, r5, r6, r7}     // Catch: java.lang.Throwable -> L9c
            java.lang.String r2 = java.lang.String.format(r2, r3, r4)     // Catch: java.lang.Throwable -> L9c
            if (r11 != r1) goto L75
            java.lang.Object r1 = com.vivo.services.qos.util.QoSUtils.sQosLock     // Catch: java.lang.Throwable -> L9c
            monitor-enter(r1)     // Catch: java.lang.Throwable -> L9c
            android.util.SparseArray<com.vivo.services.qos.util.QoSUtils$RefCount> r3 = com.vivo.services.qos.util.QoSUtils.sQoSProcessRefs     // Catch: java.lang.Throwable -> L72
            boolean r3 = r3.contains(r8)     // Catch: java.lang.Throwable -> L72
            if (r3 == 0) goto L70
            java.lang.String r3 = "PerfQoS[QoSUtils]"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L72
            r4.<init>()     // Catch: java.lang.Throwable -> L72
            java.lang.String r5 = " setQoSNative: param="
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L72
            java.lang.StringBuilder r4 = r4.append(r2)     // Catch: java.lang.Throwable -> L72
            java.lang.String r5 = ", but pid["
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L72
            java.lang.StringBuilder r4 = r4.append(r8)     // Catch: java.lang.Throwable -> L72
            java.lang.String r5 = "] is refs!"
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L72
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L72
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> L72
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L72
            monitor-exit(r0)
            return
        L70:
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L72
            goto L75
        L72:
            r3 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L72
            throw r3     // Catch: java.lang.Throwable -> L9c
        L75:
            java.lang.String r1 = "PerfQoS[QoSUtils]"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L9c
            r3.<init>()     // Catch: java.lang.Throwable -> L9c
            java.lang.String r4 = "setQoSNative: param="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> L9c
            java.lang.StringBuilder r3 = r3.append(r2)     // Catch: java.lang.Throwable -> L9c
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> L9c
            vivo.util.VSlog.i(r1, r3)     // Catch: java.lang.Throwable -> L9c
            java.lang.Object r1 = com.vivo.services.qos.util.QoSUtils.sQosLock     // Catch: java.lang.Throwable -> L9c
            monitor-enter(r1)     // Catch: java.lang.Throwable -> L9c
            com.vivo.services.rms.util.JniTool.setQoS(r2)     // Catch: java.lang.Throwable -> L97
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L97
            monitor-exit(r0)
            return
        L97:
            r3 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L97
            throw r3     // Catch: java.lang.Throwable -> L9c
        L9a:
            monitor-exit(r0)
            return
        L9c:
            r8 = move-exception
            monitor-exit(r0)
            throw r8
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.util.QoSUtils.setQoSNative(int, int, int, int):void");
    }

    public static synchronized void setQoSRscUxState(int sceneId, boolean begin) {
        if (!SUPPORT_RSC_UX_STATE) {
            VSlog.w(TAG, "unSupport setQoSRscUxState!");
        } else {
            String param = sceneId + " " + (begin ? "1" : "0");
            JniTool.writeFile(QoSConstants.QOS_RSC_UX_STATE, param);
        }
    }

    public static synchronized void setRscResumeCpus() {
        if (SUPPORT_RSC_RESUME_CPUS) {
            VSlog.i(TAG, "setRscResumeCpus");
            JniTool.writeFile(QoSConstants.RSC_RESUME_CPUS, "96");
        }
    }

    public static synchronized void setGPUPrio(int pid, int prio) {
        if (SUPPORT_GPU_PRIO) {
            String param = String.format(Locale.US, "%d %d", Integer.valueOf(pid), Integer.valueOf(prio));
            VSlog.i(TAG, "setGPUPrio " + param);
            JniTool.writeFile(QoSConstants.GPU_PRIO_PATH, param);
        }
    }

    public static synchronized void setQoSBigDataSwitch(boolean enable) {
        if (!SUPPORT_QOS_BIG_DATA_SWITCH) {
            VSlog.w(TAG, "unSupport setQoSBigDataSwitch!");
            return;
        }
        if (enable) {
            sSceneCount++;
            if (sSceneCount > 1) {
                return;
            }
        } else {
            sSceneCount--;
            if (sSceneCount > 0) {
                return;
            }
        }
        String param = enable ? "1" : "0";
        VSlog.i(TAG, " setQoSBigDataSwitch param " + param);
        JniTool.writeFile(QoSConstants.QOS_BIG_DATA_SWITCH_PATH, param);
    }

    public static int getQoSTask(int qosValue) {
        switch (qosValue) {
            case 1:
            case 129:
                return 4;
            case 4:
                return 6;
            case 16:
            case 144:
                return 2;
            case 32:
            case 160:
                return 3;
            case 64:
            case 192:
                return 1;
            default:
                return 0;
        }
    }

    public static void setProcessQoS(int pid, int qos, boolean enable) {
        int index;
        if (!SUPPORT_QOS || pid <= 0 || pid == ProcessUtils.SYSTEM_SERVER_PID || (index = getIndexFromQoS(qos)) <= 0 || index > 6) {
            return;
        }
        synchronized (sQosLock) {
            int targetIndex = 0;
            RefCount r = sQoSProcessRefs.get(pid);
            if (enable) {
                if (r == null) {
                    SparseArray<RefCount> sparseArray = sQoSProcessRefs;
                    RefCount refCountObtain = RefCount.obtain();
                    r = refCountObtain;
                    sparseArray.put(pid, refCountObtain);
                }
                int i = r.total;
                r.total = i + 1;
                if (i == 0) {
                    r.lastIndex = index;
                    targetIndex = index;
                }
                if (r.total > 1) {
                    if (r.total == 2) {
                        int[] iArr = r.counts;
                        int i2 = r.lastIndex;
                        iArr[i2] = iArr[i2] + 1;
                    }
                    int[] iArr2 = r.counts;
                    iArr2[index] = iArr2[index] + 1;
                    int i3 = 6;
                    while (true) {
                        if (i3 <= 0) {
                            break;
                        }
                        if (r.counts[i3] <= 0) {
                            i3--;
                        } else {
                            targetIndex = i3;
                            break;
                        }
                    }
                }
            } else {
                if (r == null) {
                    return;
                }
                if (r.total > 0) {
                    r.total--;
                }
                if (r.total > 0) {
                    if (r.counts[index] > 0) {
                        int[] iArr3 = r.counts;
                        iArr3[index] = iArr3[index] - 1;
                    }
                    int i4 = 6;
                    while (true) {
                        if (i4 <= 0) {
                            break;
                        }
                        if (r.counts[i4] <= 0) {
                            i4--;
                        } else {
                            targetIndex = i4;
                            break;
                        }
                    }
                } else {
                    sQoSProcessRefs.remove(pid);
                    r.resetCount();
                    r.recycle();
                }
            }
            if (r.targetType != targetIndex) {
                int targetQoS = getQoSFromIndex(targetIndex > 0 ? targetIndex : r.targetType);
                r.targetType = targetIndex;
                String param = String.format(Locale.US, "%d %d %d %d", Integer.valueOf(pid), Integer.valueOf(targetQoS), Integer.valueOf(targetIndex > 0 ? 1 : 0), 1);
                Trace.traceBegin(64L, "setProcessQoS: " + param);
                JniTool.setQoS(param);
                Trace.traceEnd(64L);
                VSlog.i(TAG, "setProcessQoS: param=" + param);
            }
        }
    }

    public static void setThreadQoS(int i, int i2, boolean z) {
        setQoSNative(i, i2, z ? 1 : 0, 0);
    }

    public static void setKswapdLimit(boolean start, String limit) {
        FileWriter fileWriter = null;
        try {
            try {
                fileWriter = new FileWriter(RSC_KSWAPD_PATH);
                String kswapdLimit = String.format(Locale.US, "%s %s", 1, limit);
                if (!start) {
                    kswapdLimit = "0";
                }
                fileWriter.write(kswapdLimit);
            } catch (IOException e) {
                VSlog.w(TAG, "Failed to write to kswapd_affinity_limit fail", e);
            }
        } finally {
            IoUtils.closeQuietly(fileWriter);
        }
    }

    public static void onProcessDied(int pid) {
        if (!SUPPORT_QOS || pid <= 0 || pid == ProcessUtils.SYSTEM_SERVER_PID) {
            return;
        }
        synchronized (sQosLock) {
            RefCount r = (RefCount) sQoSProcessRefs.removeReturnOld(pid);
            if (r != null) {
                r.resetCount();
                r.recycle();
            }
        }
    }

    private static int getIndexFromQoS(int qos) {
        switch (qos) {
            case 1:
                return 4;
            case 4:
                return 6;
            case 16:
                return 2;
            case 32:
                return 3;
            case 64:
                return 1;
            default:
                return -1;
        }
    }

    public static int getQoSFromIndex(int index) {
        switch (index) {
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

    /* JADX WARN: Removed duplicated region for block: B:14:0x0086 A[Catch: all -> 0x007f, Exception -> 0x0081, TryCatch #1 {Exception -> 0x0081, blocks: (B:8:0x007b, B:14:0x0086, B:19:0x0090, B:24:0x009e), top: B:43:0x007b }] */
    /* JADX WARN: Removed duplicated region for block: B:45:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:46:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void boosThread(int r16, int r17, boolean r18, boolean r19, int r20, boolean r21, int r22, int r23) {
        /*
            r1 = r17
            r8 = r18
            r9 = r19
            r10 = r20
            r11 = r21
            r12 = r22
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            r13 = 64
            if (r0 == 0) goto L73
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r2 = "boostForImportantThread:"
            java.lang.StringBuilder r0 = r0.append(r2)
            r15 = r16
            java.lang.StringBuilder r0 = r0.append(r15)
            java.lang.String r2 = " tid:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r2 = " enable:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r8)
            java.lang.String r2 = " isSetSvp:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r9)
            java.lang.String r2 = " svpFunc:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r10)
            java.lang.String r2 = " isSetRT:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r11)
            java.lang.String r2 = " rtFunc:"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.StringBuilder r0 = r0.append(r12)
            java.lang.String r2 = " timeout:"
            java.lang.StringBuilder r0 = r0.append(r2)
            r7 = r23
            java.lang.StringBuilder r0 = r0.append(r7)
            java.lang.String r0 = r0.toString()
            android.os.Trace.traceBegin(r13, r0)
            goto L77
        L73:
            r15 = r16
            r7 = r23
        L77:
            java.lang.String r6 = "PerfQoS[QoSUtils]"
            if (r9 == 0) goto L84
            com.android.server.ThreadPriorityBooster.setSvpThread(r1, r10, r8)     // Catch: java.lang.Throwable -> L7f java.lang.Exception -> L81
            goto L84
        L7f:
            r0 = move-exception
            goto Lbd
        L81:
            r0 = move-exception
            r13 = r6
            goto Lb2
        L84:
            if (r11 == 0) goto Lc7
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.sSetThreadRTSupport     // Catch: java.lang.Throwable -> L7f java.lang.Exception -> L81
            if (r0 != 0) goto L9e
            r0 = 8
            if (r12 > r0) goto L90
            if (r12 >= 0) goto L9e
        L90:
            java.lang.String r0 = "not support setThreadRT"
            vivo.util.VSlog.w(r6, r0)     // Catch: java.lang.Throwable -> L7f java.lang.Exception -> L81
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            if (r0 == 0) goto L9d
            android.os.Trace.traceEnd(r13)
        L9d:
            return
        L9e:
            int[] r0 = new int[]{r17}     // Catch: java.lang.Throwable -> L7f java.lang.Exception -> L81
            r4 = 2
            r2 = r18
            r3 = r22
            r5 = r23
            r13 = r6
            r6 = r16
            r7 = r0
            com.vivo.services.qos.util.RTUtils.setThreadRT(r2, r3, r4, r5, r6, r7)     // Catch: java.lang.Throwable -> L7f java.lang.Exception -> Lb1
            goto Lc7
        Lb1:
            r0 = move-exception
        Lb2:
            java.lang.String r2 = "boosThread error !!"
            vivo.util.VSlog.e(r13, r2, r0)     // Catch: java.lang.Throwable -> L7f
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            if (r0 == 0) goto Ld0
            goto Lcb
        Lbd:
            boolean r2 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            if (r2 == 0) goto Lc6
            r2 = 64
            android.os.Trace.traceEnd(r2)
        Lc6:
            throw r0
        Lc7:
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            if (r0 == 0) goto Ld0
        Lcb:
            r2 = 64
            android.os.Trace.traceEnd(r2)
        Ld0:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.util.QoSUtils.boosThread(int, int, boolean, boolean, int, boolean, int, int):void");
    }

    public static void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    private static final class RefCount {
        private static final int MAX_POOL_SIZE = 20;
        private static RefCount sPool;
        private final int[] counts = new int[7];
        private int lastIndex;
        private RefCount next;
        private int targetType;
        private int total;
        private static int sCreateCount = 0;
        private static int sPoolSize = 0;

        private RefCount() {
            sCreateCount++;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static RefCount obtain() {
            if (sPool != null) {
                RefCount r = sPool;
                sPool = r.next;
                r.next = null;
                sPoolSize--;
                return r;
            }
            return new RefCount();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void recycle() {
            if (sPoolSize < 20) {
                this.next = sPool;
                sPool = this;
                sPoolSize++;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void resetCount() {
            Arrays.fill(this.counts, 0);
        }

        private String getRefs() {
            StringBuilder sb = new StringBuilder(128);
            sb.append("[");
            boolean first = true;
            for (int index = 1; index < this.counts.length; index++) {
                if (this.counts[index] > 0) {
                    if (first) {
                        first = false;
                    } else {
                        sb.append(", ");
                    }
                    sb.append(String.format(Locale.US, "qos(%d)->count(%d)", Integer.valueOf(index), Integer.valueOf(this.counts[index])));
                }
            }
            sb.append("]");
            return sb.toString();
        }
    }
}
