package com.android.server.display.brightness.dc;

import android.content.Intent;
import android.os.ShellCommand;
import java.io.PrintWriter;

/* loaded from: classes.dex */
class DcShellCommand extends ShellCommand {
    private static final String TAG = "DcShellCommand";
    private final VivoLcmDcManager mDcManager;

    DcShellCommand(VivoLcmDcManager dcManager) {
        this.mDcManager = dcManager;
    }

    public int onCommand(String cmd) {
        if (cmd == null || this.mDcManager.onCommand(cmd, this) < 0) {
            return handleDefaultCommands(cmd);
        }
        return 0;
    }

    public void onHelp() {
        PrintWriter pw = getOutPrintWriter();
        this.mDcManager.onHelp(pw);
        Intent.printIntentArgsHelp(pw, "");
    }
}
