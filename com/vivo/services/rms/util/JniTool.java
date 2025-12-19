package com.vivo.services.rms.util;

import com.vivo.services.rms.cgrp.CgrpUtils;
import java.util.Locale;

/* loaded from: classes.dex */
public class JniTool {
    public static native int createProcessGroupWithPkg(String str, int i, int i2);

    public static native int killProcessGroupWithPkg(String str, int i, int i2);

    public static native int notifyScene(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8, int i9, long j, int i10);

    public static native String readFile(String str);

    public static native void setAffinity(int i, int i2, int i3);

    public static native void setIOFlag(String str, int i, int i2, int i3);

    public static native int setLockQoS(String str, int i);

    private static native int setProcessGroup(int i, int i2, int i3);

    public static native int setQoS(String str);

    public static native int setThreadAffinity(int i, int[] iArr);

    private static native void setThreadGroup(int i, int i2);

    public static native int writeFile(String str, String str2);

    private static native int writeRscCgroup(String str);

    public static int setProcessGroupByRsc(int pid, int policy, int flags) {
        if (CgrpUtils.isTidKernelPolicyEnable()) {
            String value = String.format(Locale.US, "%d %d %d", Integer.valueOf(pid), Integer.valueOf(policy), Integer.valueOf(flags));
            return writeRscCgroup(value);
        }
        return setProcessGroup(pid, policy, flags);
    }

    public static void setThreadGroupByRsc(int tid, int policy) {
        if (CgrpUtils.isTidKernelPolicyEnable()) {
            String value = String.format(Locale.US, "%d %d %d", Integer.valueOf(tid), Integer.valueOf(policy), 0);
            writeRscCgroup(value);
        } else {
            setThreadGroup(tid, policy);
        }
    }
}
