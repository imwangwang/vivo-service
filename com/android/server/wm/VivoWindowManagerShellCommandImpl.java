package com.android.server.wm;

import android.text.TextUtils;
import com.android.internal.os.TransferPipe;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import java.io.PrintWriter;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class VivoWindowManagerShellCommandImpl implements IVivoWindowManagerShellCommand {
    private final WindowManagerService mInternal;
    private final WindowManagerShellCommand mShell;

    public VivoWindowManagerShellCommandImpl(WindowManagerShellCommand shell, WindowManagerService service) {
        this.mShell = shell;
        this.mInternal = service;
    }

    public int runDumpWindowViewHierarchy(final PrintWriter pw) {
        if (!this.mInternal.checkCallingPermission("android.permission.DUMP", "runDumpVisibleWindowViews()")) {
            throw new SecurityException("Requires DUMP permission");
        }
        final String title = this.mShell.getNextArgRequired();
        if (TextUtils.isEmpty(title)) {
            return 0;
        }
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mInternal.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mInternal.mRoot.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoWindowManagerShellCommandImpl$$ExternalSyntheticLambda0
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$runDumpWindowViewHierarchy$0(title, pw, (WindowState) obj);
                        }
                    }, false);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            pw.println("Error fetching dump " + e.getMessage());
        }
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runDumpWindowViewHierarchy$0(String title, PrintWriter pw, WindowState w) {
        String windowName = w.getName();
        if (!TextUtils.isEmpty(windowName)) {
            String windowNameToCompare = windowName.replace(" ", "-");
            if (w.isVisible() && title.equals(windowNameToCompare)) {
                try {
                    TransferPipe pipe = new TransferPipe();
                    try {
                        w.mClient.executeCommand("dump-view-hierarchy", (String) null, pipe.getWriteFd());
                        pipe.go(this.mShell.getOutFileDescriptor(), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        pipe.kill();
                    } catch (Throwable th) {
                        pipe.kill();
                        throw th;
                    }
                } catch (Exception e) {
                    pw.println("Error fetching dump " + e.getMessage());
                }
            }
        }
    }
}
