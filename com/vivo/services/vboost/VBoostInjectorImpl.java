package com.vivo.services.vboost;

import android.content.Context;
import android.os.Bundle;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.vboost.sdk.VBoostService;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class VBoostInjectorImpl implements IVBoostInjector {
    private VBoostManager mVBoostManager;

    private VBoostInjectorImpl() {
    }

    public static VBoostInjectorImpl getInstance() {
        return VBoostInjectorImplInstance.INSTANCE;
    }

    public void initialize(Context context) {
        this.mVBoostManager = VBoostManager.getInstance();
        this.mVBoostManager.initialize(context);
        VBoostService.getInstance().publish();
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public int setBundle(int callingUid, int callingPid, int id, int apiId, Bundle bundle) {
        if (this.mVBoostManager != null) {
            return this.mVBoostManager.setBundle(callingUid, callingPid, id, apiId, bundle);
        }
        return -2;
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public Bundle getBundle(int callingUid, int callingPid, int id, int apiId, Bundle bundle) {
        if (this.mVBoostManager != null) {
            return this.mVBoostManager.getBundle(callingUid, callingPid, id, apiId, bundle);
        }
        return null;
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        this.mVBoostManager.dump(fd, pw, args);
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public void notifyProcessCreated(ProcessInfo pi) {
        if (pi != null) {
            this.mVBoostManager.notifyProcessCreated(pi.mUid, pi.mPid, pi.mPkgName, pi.mProcName);
        }
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public void notifyProcessDied(ProcessInfo pi) {
        if (pi != null) {
            this.mVBoostManager.notifyProcessDied(pi.mUid, pi.mPid, pi.mPkgName, pi.mProcName);
        }
    }

    @Override // com.vivo.services.vboost.IVBoostInjector
    public void notifySceneState(int sceneId, Bundle params) {
        this.mVBoostManager.notifySceneState(sceneId, params);
    }

    private static class VBoostInjectorImplInstance {
        private static final VBoostInjectorImpl INSTANCE = new VBoostInjectorImpl();

        private VBoostInjectorImplInstance() {
        }
    }
}
