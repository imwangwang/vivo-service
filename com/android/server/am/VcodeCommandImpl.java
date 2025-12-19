package com.android.server.am;

import android.os.ServiceManager;
import android.os.ShellCommand;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import vendor.vivo.hardware.vcode.IVcode;

/* loaded from: classes.dex */
public class VcodeCommandImpl {
    private String TAG = "VCode/CommandImpl";
    private ShellCommand mShellCommand;

    private static native int runTraceData(String str, String str2, String str3, byte[] bArr);

    private static native int runTraceEvent(String str, String str2, String str3);

    public VcodeCommandImpl(ShellCommand cmd) {
        this.mShellCommand = null;
        this.mShellCommand = cmd;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:19:0x003a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int runVcodeCommand(java.io.PrintWriter r5) throws android.os.RemoteException {
        /*
            r4 = this;
            r0 = 0
            android.os.ShellCommand r1 = r4.mShellCommand
            java.lang.String r1 = r1.getNextOption()
            r2 = 0
            if (r1 == 0) goto L64
            int r3 = r1.hashCode()
            switch(r3) {
                case 1492: goto L30;
                case 1499: goto L26;
                case 1505: goto L1c;
                case 43002099: goto L12;
                default: goto L11;
            }
        L11:
            goto L3a
        L12:
            java.lang.String r3 = "--hal"
            boolean r3 = r1.equals(r3)
            if (r3 == 0) goto L11
            r3 = 2
            goto L3b
        L1c:
            java.lang.String r3 = "-n"
            boolean r3 = r1.equals(r3)
            if (r3 == 0) goto L11
            r3 = 1
            goto L3b
        L26:
            java.lang.String r3 = "-h"
            boolean r3 = r1.equals(r3)
            if (r3 == 0) goto L11
            r3 = 3
            goto L3b
        L30:
            java.lang.String r3 = "-a"
            boolean r3 = r1.equals(r3)
            if (r3 == 0) goto L11
            r3 = r2
            goto L3b
        L3a:
            r3 = -1
        L3b:
            switch(r3) {
                case 0: goto L59;
                case 1: goto L4e;
                case 2: goto L43;
                case 3: goto L3f;
                default: goto L3e;
            }
        L3e:
            goto L64
        L3f:
            r4.dumpVcode(r5)
            return r2
        L43:
            android.os.ShellCommand r2 = r4.mShellCommand
            java.lang.String r0 = r2.getNextArgRequired()
            int r2 = r4.runVcodeCommandHal(r0, r5)
            return r2
        L4e:
            android.os.ShellCommand r2 = r4.mShellCommand
            java.lang.String r0 = r2.getNextArgRequired()
            int r2 = r4.runVcodeCommandNative(r0, r5)
            return r2
        L59:
            android.os.ShellCommand r2 = r4.mShellCommand
            java.lang.String r0 = r2.getNextArgRequired()
            int r2 = r4.runVcodeCommand(r0, r5)
            return r2
        L64:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.runVcodeCommand(java.io.PrintWriter):int");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:16:0x002c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int runVcodeCommand(java.lang.String r3, java.io.PrintWriter r4) throws android.os.RemoteException {
        /*
            r2 = this;
            r0 = 0
            if (r3 == 0) goto L40
            int r1 = r3.hashCode()
            switch(r1) {
                case -902265784: goto L21;
                case 3076010: goto L16;
                case 110620997: goto Lb;
                default: goto La;
            }
        La:
            goto L2c
        Lb:
            java.lang.String r1 = "trace"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto La
            r1 = 1
            goto L2d
        L16:
            java.lang.String r1 = "data"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto La
            r1 = 2
            goto L2d
        L21:
            java.lang.String r1 = "single"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto La
            r1 = r0
            goto L2d
        L2c:
            r1 = -1
        L2d:
            switch(r1) {
                case 0: goto L3b;
                case 1: goto L36;
                case 2: goto L31;
                default: goto L30;
            }
        L30:
            goto L40
        L31:
            int r0 = r2.runVcodeDataEvent(r4)
            return r0
        L36:
            int r0 = r2.runVcodeTraceEvent(r4)
            return r0
        L3b:
            int r0 = r2.runVcodeSingleEvent(r4)
            return r0
        L40:
            java.lang.String r1 = "Error: vcode options is error, please check it."
            r4.println(r1)
            r2.dumpVcode(r4)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.runVcodeCommand(java.lang.String, java.io.PrintWriter):int");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:13:0x003a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int runVcodeCommandNative(java.lang.String r4, java.io.PrintWriter r5) throws android.os.RemoteException {
        /*
            r3 = this;
            java.lang.String r0 = r3.TAG
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "runVcodeCommandNative cmd: "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r4)
            java.lang.String r1 = r1.toString()
            com.vivo.common.utils.VLog.d(r0, r1)
            r0 = 0
            if (r4 == 0) goto L49
            int r1 = r4.hashCode()
            switch(r1) {
                case 3076010: goto L2f;
                case 110620997: goto L24;
                default: goto L23;
            }
        L23:
            goto L3a
        L24:
            java.lang.String r1 = "trace"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L23
            r1 = r0
            goto L3b
        L2f:
            java.lang.String r1 = "data"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L23
            r1 = 1
            goto L3b
        L3a:
            r1 = -1
        L3b:
            switch(r1) {
                case 0: goto L44;
                case 1: goto L3f;
                default: goto L3e;
            }
        L3e:
            goto L49
        L3f:
            int r0 = r3.runVcodeDataNative(r5)
            return r0
        L44:
            int r0 = r3.runVcodeTraceNative(r5)
            return r0
        L49:
            java.lang.String r1 = "Error: vcode options is error, please check it."
            r5.println(r1)
            r3.dumpVcode(r5)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.runVcodeCommandNative(java.lang.String, java.io.PrintWriter):int");
    }

    private int runVcodeTraceNative(PrintWriter pw) {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        if (vcmd.moduleID == null) {
            pw.println("moduleID can't be null");
            return 0;
        }
        if (vcmd.eventID == null) {
            pw.println("eventID can't be null");
            return 0;
        }
        String params = "";
        if (vcmd.params != null) {
            for (Map.Entry<String, String> entry : vcmd.params.entrySet()) {
                params = (params + entry.getKey() + VivoWmsFoldUiUtil.COLON_SEPARATOR + entry.getValue()) + "&";
            }
        }
        try {
            runTraceEvent(vcmd.moduleID, vcmd.eventID, params);
        } catch (Exception e) {
            pw.println("runVcodeTraceNative " + e.getMessage());
        }
        return 0;
    }

    private int runVcodeDataNative(PrintWriter pw) throws IOException {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        if (vcmd.moduleID == null) {
            pw.println("moduleID can't be null");
            return 0;
        }
        if (vcmd.eventID == null) {
            pw.println("eventID can't be null");
            return 0;
        }
        if (vcmd.fullName == null) {
            pw.println("full name can't be null");
            return 0;
        }
        byte[] data = getBytefromFile(vcmd.fullName, pw);
        if (data != null) {
            VLog.d(this.TAG, "runVcodeDataNative:  data.length " + data.length + " data: " + new String(data));
            pw.println("runVcodeDataNative: length " + data.length + " data: " + new String(data));
        }
        String[] paths = vcmd.fullName.split("/");
        String fileName = paths[paths.length - 1];
        VLog.d(this.TAG, "runVcodeDataEvent:  fileName " + fileName);
        try {
            runTraceData(vcmd.moduleID, vcmd.eventID, fileName, data);
        } catch (Exception e) {
            pw.println("runVcodeDataNative " + e.getMessage());
        }
        return 0;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:13:0x003a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int runVcodeCommandHal(java.lang.String r4, java.io.PrintWriter r5) throws android.os.RemoteException {
        /*
            r3 = this;
            java.lang.String r0 = r3.TAG
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "runVcodeCommandHal cmd: "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r4)
            java.lang.String r1 = r1.toString()
            com.vivo.common.utils.VLog.d(r0, r1)
            r0 = 0
            if (r4 == 0) goto L49
            int r1 = r4.hashCode()
            switch(r1) {
                case 3076010: goto L2f;
                case 110620997: goto L24;
                default: goto L23;
            }
        L23:
            goto L3a
        L24:
            java.lang.String r1 = "trace"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L23
            r1 = r0
            goto L3b
        L2f:
            java.lang.String r1 = "data"
            boolean r1 = r4.equals(r1)
            if (r1 == 0) goto L23
            r1 = 1
            goto L3b
        L3a:
            r1 = -1
        L3b:
            switch(r1) {
                case 0: goto L44;
                case 1: goto L3f;
                default: goto L3e;
            }
        L3e:
            goto L49
        L3f:
            int r0 = r3.runVcodeDataHal(r5)
            return r0
        L44:
            int r0 = r3.runVcodeTraceHal(r5)
            return r0
        L49:
            java.lang.String r1 = "Error: vcode options is error, please check it."
            r5.println(r1)
            r3.dumpVcode(r5)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.runVcodeCommandHal(java.lang.String, java.io.PrintWriter):int");
    }

    private int runVcodeTraceHal(PrintWriter pw) {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        if (vcmd.moduleID == null) {
            pw.println("moduleID can't be null");
            return 0;
        }
        if (vcmd.eventID == null) {
            pw.println("eventID can't be null");
            return 0;
        }
        String params = "";
        if (vcmd.params != null) {
            for (Map.Entry<String, String> entry : vcmd.params.entrySet()) {
                params = (params + entry.getKey() + VivoWmsFoldUiUtil.COLON_SEPARATOR + entry.getValue()) + "&";
            }
        }
        try {
            IVcode service = IVcode.Stub.asInterface(ServiceManager.waitForService("vendor.vivo.hardware.vcode.IVcode/default"));
            if (service != null) {
                service.trackEvent(vcmd.moduleID, vcmd.eventID, params);
            }
        } catch (Exception e) {
            pw.println("runVcodeTraceHal " + e.getMessage());
        }
        return 0;
    }

    private int runVcodeDataHal(PrintWriter pw) throws IOException {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        if (vcmd.moduleID == null) {
            pw.println("moduleID can't be null");
            return 0;
        }
        if (vcmd.eventID == null) {
            pw.println("eventID can't be null");
            return 0;
        }
        if (vcmd.fullName == null) {
            pw.println("full name can't be null");
            return 0;
        }
        byte[] data = getBytefromFile(vcmd.fullName, pw);
        if (data == null) {
            pw.println("runVcodeDataHal data is null");
            return 0;
        }
        VLog.d(this.TAG, "runVcodeDataHal:  data.length " + data.length + " data: " + new String(data));
        pw.println("runVcodeDataHal: length " + data.length + " data: " + new String(data));
        String[] paths = vcmd.fullName.split("/");
        String fileName = paths[paths.length - 1];
        VLog.d(this.TAG, "runVcodeDataHal:  fileName " + fileName);
        try {
            IVcode service = IVcode.Stub.asInterface(ServiceManager.waitForService("vendor.vivo.hardware.vcode.IVcode/default"));
            if (service != null) {
                service.trackEventData(vcmd.moduleID, vcmd.eventID, fileName, data, data.length);
            }
        } catch (Exception e) {
            pw.println("runVcodeDataHal " + e.getMessage());
        }
        return 0;
    }

    private int runVcodeSingleEvent(PrintWriter pw) {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        try {
            EventTransfer.getInstance().singleEvent(vcmd.moduleID, vcmd.eventID, vcmd.startTime, vcmd.duration, vcmd.params);
            return 0;
        } catch (IllegalArgumentException e) {
            pw.println("runVcodeSingleEvent " + e.getMessage());
            return 0;
        }
    }

    private int runVcodeTraceEvent(PrintWriter pw) {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        try {
            EventTransfer.getInstance().traceEvent(vcmd.moduleID, vcmd.eventID, vcmd.pierceParams, vcmd.params);
            return 0;
        } catch (IllegalArgumentException e) {
            pw.println("runVcodeTraceEvent " + e.getMessage());
            return 0;
        }
    }

    private int runVcodeDataEvent(PrintWriter pw) throws IOException {
        VcodeCommand vcmd = parseVcodeCommandArfs(pw);
        if (vcmd.fullName == null) {
            pw.println("full name can't be null");
            return 0;
        }
        byte[] data = getBytefromFile(vcmd.fullName, pw);
        if (data != null) {
            VLog.d(this.TAG, "runVcodeDataEvent:  data.length" + data.length + " data: " + new String(data));
            pw.println("runVcodeDataEvent: length " + data.length + " data: " + new String(data));
        }
        String[] paths = vcmd.fullName.split("/");
        String fileName = paths[paths.length - 1];
        VLog.d(this.TAG, "runVcodeDataEvent:  fileName " + fileName);
        try {
            if (data != null) {
                EventTransfer.getInstance().dataEvent(vcmd.moduleID, vcmd.eventID, fileName, data, data.length);
            } else {
                EventTransfer.getInstance().dataEvent(vcmd.moduleID, vcmd.eventID, fileName, data, 0);
            }
        } catch (IllegalArgumentException e) {
            pw.println("runVcodeDataEvent" + e.getMessage());
        }
        return 0;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:29:0x005f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private com.android.server.am.VcodeCommandImpl.VcodeCommand parseVcodeCommandArfs(java.io.PrintWriter r7) {
        /*
            r6 = this;
            r0 = 0
            r1 = 0
            r2 = 0
            com.android.server.am.VcodeCommandImpl$VcodeCommand r3 = new com.android.server.am.VcodeCommandImpl$VcodeCommand
            r3.<init>()
        L8:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextOption()
            r0 = r4
            if (r4 == 0) goto Ldb
            int r4 = r0.hashCode()
            switch(r4) {
                case 1496: goto L55;
                case 1497: goto L4b;
                case 1504: goto L41;
                case 1507: goto L37;
                case 1387288: goto L2d;
                case 1387303: goto L23;
                case 1387424: goto L19;
                default: goto L18;
            }
        L18:
            goto L5f
        L19:
            java.lang.String r4 = "--pp"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 3
            goto L60
        L23:
            java.lang.String r4 = "--ls"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 4
            goto L60
        L2d:
            java.lang.String r4 = "--ld"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 5
            goto L60
        L37:
            java.lang.String r4 = "-p"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 2
            goto L60
        L41:
            java.lang.String r4 = "-m"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 0
            goto L60
        L4b:
            java.lang.String r4 = "-f"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 6
            goto L60
        L55:
            java.lang.String r4 = "-e"
            boolean r4 = r0.equals(r4)
            if (r4 == 0) goto L18
            r4 = 1
            goto L60
        L5f:
            r4 = -1
        L60:
            switch(r4) {
                case 0: goto Ld0;
                case 1: goto Lc7;
                case 2: goto Lb5;
                case 3: goto La3;
                case 4: goto L96;
                case 5: goto L89;
                case 6: goto L80;
                default: goto L63;
            }
        L63:
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "Error: "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r0)
            java.lang.String r5 = " options is not support!"
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.String r4 = r4.toString()
            r7.println(r4)
            goto Ld9
        L80:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextArgRequired()
            r3.fullName = r4
            goto Ld9
        L89:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextArgRequired()
            long r4 = java.lang.Long.parseLong(r4)
            r3.duration = r4
            goto Ld9
        L96:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextArgRequired()
            long r4 = java.lang.Long.parseLong(r4)
            r3.startTime = r4
            goto Ld9
        La3:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r1 = r4.getNextArgRequired()
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r2 = r4.getNextArgRequired()
            java.util.HashMap<java.lang.String, java.lang.String> r4 = r3.pierceParams
            r4.put(r1, r2)
            goto Ld9
        Lb5:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r1 = r4.getNextArgRequired()
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r2 = r4.getNextArgRequired()
            java.util.HashMap<java.lang.String, java.lang.String> r4 = r3.params
            r4.put(r1, r2)
            goto Ld9
        Lc7:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextArgRequired()
            r3.eventID = r4
            goto Ld9
        Ld0:
            android.os.ShellCommand r4 = r6.mShellCommand
            java.lang.String r4 = r4.getNextArgRequired()
            r3.moduleID = r4
        Ld9:
            goto L8
        Ldb:
            r3.dumpVcodeArgs(r7)
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.parseVcodeCommandArfs(java.io.PrintWriter):com.android.server.am.VcodeCommandImpl$VcodeCommand");
    }

    /* JADX WARN: Removed duplicated region for block: B:52:0x0120  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x0125 A[RETURN] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public byte[] getBytefromFile(java.lang.String r11, java.io.PrintWriter r12) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 389
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VcodeCommandImpl.getBytefromFile(java.lang.String, java.io.PrintWriter):byte[]");
    }

    public void dumpVcode(PrintWriter pw) {
        pw.println("Vcode dump options");
        pw.println("adb shell am vcode [-a <single/trace/data>]");
        pw.println("    [-a <single/trace/data>]: Event transfer type for Framework");
        pw.println("        [-a <single>]: singleEvent");
        pw.println("        [-a <trace>]: traceEvent");
        pw.println("        [-a <data>]: dataEvent");
        pw.println("    [-n <trace/data>]: Event transfer type for native");
        pw.println("        [-n <trace>]: traceEvent");
        pw.println("        [-n <data>]: dataEvent");
        pw.println("    [--hal <trace/data>]: Event transfer type for hal");
        pw.println("        [--hal <trace>]: traceEvent");
        pw.println("        [--hal <data>]: dataEvent");
        pw.println("    [-m <moduleId>]");
        pw.println("    [-e <eventId>]");
        pw.println("    [-p <key value>]: Params");
        pw.println("    [--pp <key value>]: Pierce Params ");
        pw.println("    [--ls <starttime>]");
        pw.println("    [--ld <duration>]");
        pw.println("    [-f <fullname>]");
        pw.println("    [-h for help]");
    }

    private class VcodeCommand {
        public HashMap<String, String> params;
        public HashMap<String, String> pierceParams;
        public String moduleID = null;
        public String eventID = null;
        public long startTime = -1;
        public long duration = -1;
        public String fullName = null;

        public VcodeCommand() {
            this.params = null;
            this.pierceParams = null;
            this.params = new HashMap<>();
            this.pierceParams = new HashMap<>();
        }

        public void dumpVcodeArgs(PrintWriter pw) {
            pw.println(" vcode args dump ");
            pw.println(" ");
            pw.println(" moduleID: " + this.moduleID);
            pw.println(" eventID: " + this.eventID);
            if (this.params != null) {
                for (Map.Entry<String, String> entry : this.params.entrySet()) {
                    pw.println(" params key: " + entry.getKey() + " value: " + entry.getValue());
                }
            } else {
                pw.println(" params: is null");
            }
            if (this.pierceParams != null) {
                for (Map.Entry<String, String> entry2 : this.pierceParams.entrySet()) {
                    pw.println(" pierce-params key: " + entry2.getKey() + " value: " + entry2.getValue());
                }
            } else {
                pw.println(" pierceParams: is null");
            }
            if (this.startTime != -1) {
                pw.println(" startTime: " + this.startTime);
            }
            if (this.duration != -1) {
                pw.println(" duration: " + this.duration);
            }
            if (this.fullName != null) {
                pw.println(" fullName: " + this.fullName);
            }
        }
    }
}
