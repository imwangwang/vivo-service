package com.android.server.am;

import android.os.RemoteException;
import android.os.ShellCommand;
import com.android.server.wm.VivoMultiLandsWindowService;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class VivoActivityManagerShellCommandImpl implements IVivoActivityManagerShellCommand {
    private long WAIT_TIME = 1000;

    public int runVcodeCommand(ShellCommand sc, PrintWriter pw) throws RemoteException {
        VcodeCommandImpl vcmd = new VcodeCommandImpl(sc);
        vcmd.runVcodeCommand(pw);
        return 0;
    }

    public int dumpMgcForMultiLandscape(int displayId, PrintWriter pw, String mgs) {
        if (VivoMultiLandsWindowService.getInstance(displayId) != null) {
            VivoMultiLandsWindowService.getInstance(displayId).dumpMgcForMultiLandscape(pw, mgs);
            return 0;
        }
        return 0;
    }
}
