package com.android.server.wm;

import android.view.WindowManager;
import java.util.function.LongConsumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformTransitionAnimStartConsumer implements LongConsumer {
    private final String TAG = "VivoFreeformTransitionAnimStartConsumer";
    private int mMixedType;
    private Task mTarget;
    private Transition mTransition;
    private WindowManagerService mWmService;

    public VivoFreeformTransitionAnimStartConsumer(Transition startTransition, Task target, int mixedType) {
        this.mTransition = startTransition;
        this.mTarget = target;
        this.mWmService = target.mWmService;
        this.mMixedType = mixedType;
        VSlog.d("VivoFreeformTransitionAnimStartConsumer", "create for " + this.mTransition);
    }

    @Override // java.util.function.LongConsumer
    public void accept(long value) {
        int type = this.mTransition.mType;
        VSlog.d("VivoFreeformTransitionAnimStartConsumer", "accept for " + WindowManager.transitTypeToString(type));
        switch (type) {
            case 6:
            case 1500:
            case 1506:
            case 1511:
                if (this.mMixedType == 1502) {
                    onMinimizeStart(value);
                    if (this.mTarget.mDisplayContent != null && this.mTarget.mDisplayContent.getAsyncRotationController() != null) {
                        VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().resetFreeFormRecordBounds(this.mTarget);
                        break;
                    }
                }
                break;
            case VivoSplitScreenManagerService.VIVO_RESTRICTION_LIST_APP_DISABLED_APP /* 1501 */:
                this.mTarget.mWmService.removeShowingFreeformResizeGuide(this.mTarget);
                break;
            case 1502:
                onMinimizeStart(value);
                break;
        }
    }

    @Override // java.util.function.LongConsumer
    public LongConsumer andThen(LongConsumer longConsumer) {
        return super.andThen(longConsumer);
    }

    public static boolean shouldConsume(int type, int mixedType) {
        return type == 1502 || mixedType == 1502 || type == 1501;
    }

    private void onMinimizeStart(final long value) {
        VSlog.d("VivoFreeformTransitionAnimStartConsumer", "onMinimizeStart");
        VivoFreeformUtils.postWmsRunLocked(new Runnable() { // from class: com.android.server.wm.VivoFreeformTransitionAnimStartConsumer$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onMinimizeStart$0(value);
            }
        }, this.mWmService);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onMinimizeStart$0(long endTime) {
        ActivityRecord target = this.mTarget.getTopNonFinishingActivity();
        this.mWmService.getVivoInjectInstance().notifyMinimizeFreeFormAnimStatus(target != null ? target.appToken : null, "start", endTime);
    }
}
