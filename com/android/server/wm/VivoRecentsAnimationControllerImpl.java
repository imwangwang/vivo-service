package com.android.server.wm;

import android.os.Process;
import android.view.RemoteAnimationTarget;
import com.android.server.AnimationThread;
import com.android.server.ThreadPriorityBooster;
import java.util.ArrayList;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRecentsAnimationControllerImpl implements IVivoRecentsAnimationController {
    static final String TAG = "VivoRecentsAnimationControllerImpl";
    private RecentsAnimationController mController;
    private int mDisplayId;
    private final ArrayList<AnimationAdapter> mPendingBarsAnimations = new ArrayList<>();
    private WindowManagerService mService;

    public VivoRecentsAnimationControllerImpl(RecentsAnimationController controller, WindowManagerService wms, int displayId) {
        this.mController = controller;
        this.mService = wms;
        this.mDisplayId = displayId;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public RemoteAnimationTarget[] startBarAnimations() {
        DisplayContent dc = this.mService.mRoot.getDisplayContent(this.mDisplayId);
        if (dc != null) {
            return dc.startRemoteAnimationForBars(0L, 0L, new Consumer() { // from class: com.android.server.wm.VivoRecentsAnimationControllerImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$startBarAnimations$0((AnimationAdapter) obj);
                }
            }, this.mPendingBarsAnimations);
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startBarAnimations$0(AnimationAdapter adapter) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mPendingBarsAnimations.remove(adapter);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void recentAnimationThreadBoost(boolean boost) {
        int tid = Process.myTid();
        if (tid != AnimationThread.get().getThreadId()) {
            return;
        }
        ThreadPriorityBooster.setSvpThread(tid, 3, boost);
    }
}
