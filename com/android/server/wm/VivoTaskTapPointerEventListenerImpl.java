package com.android.server.wm;

import android.content.Context;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoTaskTapPointerEventListenerImpl implements IVivoTaskTapPointerEventListener {
    public AbsVivoPerfManager mPerfObj;

    public VivoTaskTapPointerEventListenerImpl() {
        this.mPerfObj = null;
        if (this.mPerfObj == null) {
            this.mPerfObj = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
    }

    public void onPointerEventBoost() {
        if (VivoActivityTaskSupervisorImpl.mIsPerfBoostAcquired && this.mPerfObj != null) {
            if (VivoActivityTaskSupervisorImpl.mPerfHandle > 0) {
                this.mPerfObj.perfLockReleaseHandler(VivoActivityTaskSupervisorImpl.mPerfHandle);
                VivoActivityTaskSupervisorImpl.mPerfHandle = -1;
            }
            VivoActivityTaskSupervisorImpl.mIsPerfBoostAcquired = false;
        }
        if (VivoActivityTaskSupervisorImpl.mPerfSendTapHint && this.mPerfObj != null) {
            this.mPerfObj.perfHint(4163, (String) null);
            VivoActivityTaskSupervisorImpl.mPerfSendTapHint = false;
        }
        if (VivoRootWindowContainerImpl.mIsPerfBoostAcquired && this.mPerfObj != null) {
            if (VivoRootWindowContainerImpl.mPerfHandle > 0) {
                this.mPerfObj.perfLockReleaseHandler(VivoRootWindowContainerImpl.mPerfHandle);
                VivoRootWindowContainerImpl.mPerfHandle = -1;
            }
            VivoRootWindowContainerImpl.mIsPerfBoostAcquired = false;
        }
        if (VivoRootWindowContainerImpl.mPerfSendTapHint && this.mPerfObj != null) {
            this.mPerfObj.perfHint(4163, (String) null);
            VivoRootWindowContainerImpl.mPerfSendTapHint = false;
        }
    }
}
