package com.android.server.biometrics.sensors.fingerprint;

import android.os.RemoteException;
import android.os.ShellCommand;
import com.android.server.wm.SnapshotWindow;
import com.vivo.fingerprint.ui.IFingerprintUi;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class FingerprintUiShellCommand extends ShellCommand {
    private static final String TAG = "FingerprintUiShellCommand";
    private final IFingerprintUi mInterface;
    private SnapshotWindow mSnapshotWindow;

    public FingerprintUiShellCommand(IFingerprintUi service, SnapshotWindow snapshotWindow) {
        this.mInterface = service;
        this.mSnapshotWindow = snapshotWindow;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:8:0x0010  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int onCommand(java.lang.String r6) {
        /*
            r5 = this;
            if (r6 != 0) goto L7
            int r0 = r5.handleDefaultCommands(r6)
            return r0
        L7:
            r0 = -1
            int r1 = r6.hashCode()     // Catch: android.os.RemoteException -> L89
            r2 = 0
            switch(r1) {
                case -1834189773: goto L47;
                case -1325619688: goto L3c;
                case 737795554: goto L31;
                case 1419093465: goto L26;
                case 1612300298: goto L1c;
                case 1629310709: goto L11;
                default: goto L10;
            }     // Catch: android.os.RemoteException -> L89
        L10:
            goto L52
        L11:
            java.lang.String r1 = "expand-notifications"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = r2
            goto L53
        L1c:
            java.lang.String r1 = "check-support"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = 1
            goto L53
        L26:
            java.lang.String r1 = "unlock-dumpfile"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = 5
            goto L53
        L31:
            java.lang.String r1 = "unlock-solution"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = 4
            goto L53
        L3c:
            java.lang.String r1 = "show-dialog"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = 2
            goto L53
        L47:
            java.lang.String r1 = "hide-dialog"
            boolean r1 = r6.equals(r1)     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L10
            r1 = 3
            goto L53
        L52:
            r1 = r0
        L53:
            switch(r1) {
                case 0: goto L83;
                case 1: goto L73;
                case 2: goto L6e;
                case 3: goto L69;
                case 4: goto L5b;
                case 5: goto L5b;
                default: goto L56;
            }     // Catch: android.os.RemoteException -> L89
        L56:
            int r0 = r5.handleDefaultCommands(r6)     // Catch: android.os.RemoteException -> L89
            goto L88
        L5b:
            com.android.server.wm.SnapshotWindow r1 = r5.mSnapshotWindow     // Catch: android.os.RemoteException -> L89
            if (r1 == 0) goto L68
            java.lang.String r1 = r5.getNextArgRequired()     // Catch: android.os.RemoteException -> L89
            com.android.server.wm.SnapshotWindow r3 = r5.mSnapshotWindow     // Catch: android.os.RemoteException -> L89
            r3.dumpSnapshot(r6, r1)     // Catch: android.os.RemoteException -> L89
        L68:
            return r2
        L69:
            int r0 = r5.runHideDialog()     // Catch: android.os.RemoteException -> L89
            return r0
        L6e:
            int r0 = r5.runShowDialog()     // Catch: android.os.RemoteException -> L89
            return r0
        L73:
            java.io.PrintWriter r1 = r5.getOutPrintWriter()     // Catch: android.os.RemoteException -> L89
            boolean r3 = android.service.quicksettings.TileService.isQuickSettingsSupported()     // Catch: android.os.RemoteException -> L89
            java.lang.String r3 = java.lang.String.valueOf(r3)     // Catch: android.os.RemoteException -> L89
            r1.println(r3)     // Catch: android.os.RemoteException -> L89
            return r2
        L83:
            int r0 = r5.runExpandNotifications()     // Catch: android.os.RemoteException -> L89
            return r0
        L88:
            return r0
        L89:
            r1 = move-exception
            java.io.PrintWriter r2 = r5.getOutPrintWriter()
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = "Remote exception: "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r1)
            java.lang.String r3 = r3.toString()
            r2.println(r3)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.biometrics.sensors.fingerprint.FingerprintUiShellCommand.onCommand(java.lang.String):int");
    }

    private int runExpandNotifications() throws RemoteException {
        return 0;
    }

    private int runShowDialog() throws RemoteException {
        return 0;
    }

    private int runHideDialog() throws RemoteException {
        return 0;
    }

    public void onHelp() {
        PrintWriter pw = getOutPrintWriter();
        pw.println("Status bar commands:");
        pw.println("  help");
        pw.println("    Print this help text.");
        pw.println("");
        pw.println("  expand-notifications");
        pw.println("    Open the notifications panel.");
        pw.println("");
        pw.println("  check-support");
        pw.println("    Check if this device supports QS + APIs");
        pw.println("");
        pw.println("  show-dialog");
        pw.println("    Show fingerprint dialog");
        pw.println("");
        pw.println("  hide-dialog");
        pw.println("    Hide fingerprint dialog");
        pw.println("");
        pw.println("  unlock-solution");
        pw.println("    snaphot:use snapshot to unlock");
        pw.println("    google:use google to unlock");
        pw.println("    reset:reset status");
        pw.println("");
        pw.println("  unlock-dumpfile");
        pw.println("    1:dump snapshot file");
        pw.println("    0:reset dump");
    }
}
