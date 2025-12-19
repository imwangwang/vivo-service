package com.android.server.wm;

import android.view.RemoteAnimationAdapter;
import android.view.RemoteAnimationTarget;
import com.android.server.wm.BarAnimController;
import java.util.ArrayList;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRemoteAnimationControllerImpl implements IVivoRemoteAnimationController {
    static final String TAG = "VivoRemoteAnimationControllerImpl";
    private final ArrayList<AnimationAdapter> mPendingBarsAnimations = new ArrayList<>();
    RemoteAnimationAdapter mRemoteAnimationAdapter;
    WindowManagerService mService;

    public VivoRemoteAnimationControllerImpl(RemoteAnimationAdapter adapter, WindowManagerService wms) {
        this.mRemoteAnimationAdapter = adapter;
        this.mService = wms;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public RemoteAnimationTarget[] startBarAnimations() {
        DisplayContent dc = this.mService.mRoot.getTopFocusedDisplayContent();
        if (dc != null) {
            return dc.startRemoteAnimationForBars(0L, 0L, new Consumer() { // from class: com.android.server.wm.VivoRemoteAnimationControllerImpl$$ExternalSyntheticLambda0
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

    public void removeBarAnimations() {
        for (int i = this.mPendingBarsAnimations.size() - 1; i >= 0; i--) {
            BarAnimController.BarAnimationAdapter adapter = (BarAnimController.BarAnimationAdapter) this.mPendingBarsAnimations.get(i);
            removeAnimation(adapter);
        }
    }

    private void removeAnimation(BarAnimController.BarAnimationAdapter adapter) {
        if (adapter == null) {
            return;
        }
        VSlog.d(TAG, "removeBarsAnimation for type=" + adapter.getToken().windowType);
        adapter.getLeashFinishedCallback().onAnimationFinished(adapter.getLastAnimationType(), adapter);
        this.mPendingBarsAnimations.remove(adapter);
    }
}
