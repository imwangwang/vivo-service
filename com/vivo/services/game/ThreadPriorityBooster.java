package com.vivo.services.game;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ThreadPriorityBooster {
    private static final String RSC_SVP_PATH = "/sys/rsc/rsc_svp";
    private static final String TAG = "ThreadPriorityBooster";
    private static final String VSR_THREAD_NAME = "VSRThread";
    private static FileWriter sRscSVPWriter;
    private static final boolean RSC_SVP_SUPPORTED = new File("/sys/rsc/rsc_svp").exists();
    private static final Object sRscLock = new Object();

    public static void setSvpForVSRThread(int pid, int tid, boolean enable) {
        if (RSC_SVP_SUPPORTED && checkIfVSRThread(pid, tid)) {
            realSetSvpThread(tid, enable);
        }
    }

    private static boolean checkIfVSRThread(int pid, int tid) throws IOException {
        if (pid <= 0 || tid <= 0) {
            return false;
        }
        String commPath = String.format("proc/%d/task/%d/comm", Integer.valueOf(pid), Integer.valueOf(tid));
        BufferedReader reader = null;
        try {
            try {
                reader = new BufferedReader(new FileReader(commPath));
                boolean zEquals = VSR_THREAD_NAME.equals(reader.readLine());
                try {
                    reader.close();
                } catch (Exception e) {
                    VSlog.e(TAG, e.getMessage());
                }
                return zEquals;
            } catch (Exception e2) {
                VSlog.e(TAG, e2.getMessage());
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (Exception e3) {
                        VSlog.e(TAG, e3.getMessage());
                    }
                }
                return false;
            }
        } catch (Throwable th) {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception e4) {
                    VSlog.e(TAG, e4.getMessage());
                }
            }
            throw th;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:20:0x006b A[Catch: all -> 0x006d, DONT_GENERATE, TryCatch #0 {, blocks: (B:4:0x0003, B:6:0x0007, B:10:0x001b, B:12:0x001f, B:16:0x002d, B:20:0x006b, B:19:0x0062, B:9:0x0012), top: B:25:0x0003, inners: #1, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:27:0x001f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private static void realSetSvpThread(int r6, boolean r7) {
        /*
            java.lang.Object r0 = com.vivo.services.game.ThreadPriorityBooster.sRscLock
            monitor-enter(r0)
            java.io.FileWriter r1 = com.vivo.services.game.ThreadPriorityBooster.sRscSVPWriter     // Catch: java.lang.Throwable -> L6d
            if (r1 != 0) goto L1b
            java.io.FileWriter r1 = new java.io.FileWriter     // Catch: java.lang.Exception -> L11 java.lang.Throwable -> L6d
            java.lang.String r2 = "/sys/rsc/rsc_svp"
            r1.<init>(r2)     // Catch: java.lang.Exception -> L11 java.lang.Throwable -> L6d
            com.vivo.services.game.ThreadPriorityBooster.sRscSVPWriter = r1     // Catch: java.lang.Exception -> L11 java.lang.Throwable -> L6d
            goto L1b
        L11:
            r1 = move-exception
            java.lang.String r2 = "ThreadPriorityBooster"
            java.lang.String r3 = r1.getMessage()     // Catch: java.lang.Throwable -> L6d
            vivo.util.VSlog.e(r2, r3)     // Catch: java.lang.Throwable -> L6d
        L1b:
            java.io.FileWriter r1 = com.vivo.services.game.ThreadPriorityBooster.sRscSVPWriter     // Catch: java.lang.Throwable -> L6d
            if (r1 == 0) goto L6b
            java.util.Locale r1 = java.util.Locale.US     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.String r2 = "%d %d %d"
            java.lang.Integer r3 = java.lang.Integer.valueOf(r6)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            r4 = 0
            if (r7 == 0) goto L2c
            r5 = 1
            goto L2d
        L2c:
            r5 = r4
        L2d:
            java.lang.Integer r5 = java.lang.Integer.valueOf(r5)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.Integer r4 = java.lang.Integer.valueOf(r4)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.Object[] r3 = new java.lang.Object[]{r3, r5, r4}     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.String r1 = java.lang.String.format(r1, r2, r3)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.io.FileWriter r2 = com.vivo.services.game.ThreadPriorityBooster.sRscSVPWriter     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            r2.write(r1)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.io.FileWriter r2 = com.vivo.services.game.ThreadPriorityBooster.sRscSVPWriter     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            r2.flush()     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.String r2 = "ThreadPriorityBooster"
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            r3.<init>()     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.String r4 = "realSetSvpThread: params="
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.StringBuilder r3 = r3.append(r1)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            vivo.util.VSlog.i(r2, r3)     // Catch: java.lang.Exception -> L61 java.lang.Throwable -> L6d
            goto L6b
        L61:
            r1 = move-exception
            java.lang.String r2 = "ThreadPriorityBooster"
            java.lang.String r3 = r1.getMessage()     // Catch: java.lang.Throwable -> L6d
            vivo.util.VSlog.e(r2, r3)     // Catch: java.lang.Throwable -> L6d
        L6b:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L6d
            return
        L6d:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L6d
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.ThreadPriorityBooster.realSetSvpThread(int, boolean):void");
    }
}
