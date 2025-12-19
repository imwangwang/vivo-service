package com.vivo.services.autorecover;

import android.os.ShellCommand;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class SystemAutoRecoverShellCommand extends ShellCommand {
    private final SystemAutoRecoverService mService;

    public SystemAutoRecoverShellCommand(SystemAutoRecoverService service) {
        this.mService = service;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int onCommand(java.lang.String r7) {
        /*
            r6 = this;
            java.lang.String r0 = "persist.vivo.sars.dump"
            r1 = 0
            boolean r0 = android.os.SystemProperties.getBoolean(r0, r1)
            if (r0 != 0) goto Lb
            return r1
        Lb:
            if (r7 != 0) goto L12
            int r1 = r6.handleDefaultCommands(r7)
            return r1
        L12:
            java.io.PrintWriter r2 = r6.getOutPrintWriter()
            int r3 = r7.hashCode()     // Catch: java.lang.Exception -> L6d
            r4 = 1
            switch(r3) {
                case -1298848381: goto L35;
                case 1430702443: goto L2a;
                case 1671308008: goto L1f;
                default: goto L1e;
            }     // Catch: java.lang.Exception -> L6d
        L1e:
            goto L40
        L1f:
            java.lang.String r3 = "disable"
            boolean r3 = r7.equals(r3)     // Catch: java.lang.Exception -> L6d
            if (r3 == 0) goto L1e
            r3 = r4
            goto L41
        L2a:
            java.lang.String r3 = "setparam"
            boolean r3 = r7.equals(r3)     // Catch: java.lang.Exception -> L6d
            if (r3 == 0) goto L1e
            r3 = 2
            goto L41
        L35:
            java.lang.String r3 = "enable"
            boolean r3 = r7.equals(r3)     // Catch: java.lang.Exception -> L6d
            if (r3 == 0) goto L1e
            r3 = r1
            goto L41
        L40:
            r3 = -1
        L41:
            switch(r3) {
                case 0: goto L61;
                case 1: goto L57;
                case 2: goto L49;
                default: goto L44;
            }     // Catch: java.lang.Exception -> L6d
        L44:
            int r1 = r6.handleDefaultCommands(r7)     // Catch: java.lang.Exception -> L6d
            goto L6c
        L49:
            java.lang.String r3 = r6.getNextArgRequired()     // Catch: java.lang.Exception -> L6d
            java.lang.String r4 = r6.getNextArgRequired()     // Catch: java.lang.Exception -> L6d
            com.vivo.services.autorecover.SystemAutoRecoverService r5 = r6.mService     // Catch: java.lang.Exception -> L6d
            r5.setParam(r3, r4)     // Catch: java.lang.Exception -> L6d
            goto L6b
        L57:
            java.lang.String r3 = r6.getNextArgRequired()     // Catch: java.lang.Exception -> L6d
            com.vivo.services.autorecover.SystemAutoRecoverService r4 = r6.mService     // Catch: java.lang.Exception -> L6d
            r4.forceEnable(r3, r1)     // Catch: java.lang.Exception -> L6d
            goto L6b
        L61:
            java.lang.String r3 = r6.getNextArgRequired()     // Catch: java.lang.Exception -> L6d
            com.vivo.services.autorecover.SystemAutoRecoverService r5 = r6.mService     // Catch: java.lang.Exception -> L6d
            r5.forceEnable(r3, r4)     // Catch: java.lang.Exception -> L6d
        L6b:
            goto L84
        L6c:
            return r1
        L6d:
            r3 = move-exception
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "SystemAutoRecoverShellCommand cause exception: "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r3)
            java.lang.String r4 = r4.toString()
            r2.println(r4)
        L84:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.SystemAutoRecoverShellCommand.onCommand(java.lang.String):int");
    }

    public void onHelp() {
        PrintWriter pw = getOutPrintWriter();
        pw.println("System auto recover service command options");
        pw.println("  help");
        pw.println("      Print this help text.");
        pw.println("  enable/disable");
        pw.println("      Enable or disable features.");
        pw.println("    input-check");
        pw.println("      Check transparent or black window from input.");
        pw.println("    focus-change-check");
        pw.println("      Check invalid window size or alpha from focus change.");
        pw.println("    punish");
        pw.println("      Punish exception source immediately.");
        pw.println("    force-stop-freezing");
        pw.println("      Force recover Display Frozen issue.");
        pw.println("    starting-window-back-key-opt");
        pw.println("      Go home when back key trigger with starting window shown.");
        pw.println("    punish-all");
        pw.println("      All exception source will be punished.");
        pw.println("    ignore-debug");
        pw.println("      Punish exception source even in debug mode");
        pw.println("    nofocus-force-bg-recover");
        pw.println("      Force recover no focus time out issue when background");
        pw.println("    nofocus-force-fg-recover");
        pw.println("      Force recover no focus time out issue when foreground");
        pw.println("    try_simulate_back_key");
        pw.println("      Try to simulate back key when transparent window or invalid size window issue occurred");
        pw.println("  setParam");
        pw.println("      Set parameter of features.");
    }
}
