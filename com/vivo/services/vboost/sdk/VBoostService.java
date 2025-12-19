package com.vivo.services.vboost.sdk;

import android.os.Bundle;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.vivo.services.vboost.VBoostInjectorImpl;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VBoostService extends VBoostNative {
    private static final String TAG = "VBoost[VBoostService]";

    private VBoostService() {
    }

    public static VBoostService getInstance() {
        return VBoostServiceInstance.INSTANCE;
    }

    public void publish() {
        try {
            ServiceManager.addService(VBoostNative.SERVICE_NAME, VBoostServiceInstance.INSTANCE);
        } catch (Exception e) {
            VSlog.e(TAG, "VBoostService addService fail!!!", e);
        }
    }

    @Override // com.vivo.services.vboost.sdk.IVBoost
    public int setBundle(int callingPid, int id, int apiId, Bundle bundle) throws RemoteException {
        return VBoostInjectorImpl.getInstance().setBundle(getCallingUid(), callingPid, id, apiId, bundle);
    }

    @Override // com.vivo.services.vboost.sdk.IVBoost
    public Bundle getBundle(int callingPid, int id, int apiId, Bundle bundle) throws RemoteException {
        return VBoostInjectorImpl.getInstance().getBundle(getCallingUid(), callingPid, id, apiId, bundle);
    }

    @Override // android.os.Binder
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        VBoostInjectorImpl.getInstance().dump(fd, pw, args);
    }

    private static class VBoostServiceInstance {
        private static final VBoostService INSTANCE = new VBoostService();

        private VBoostServiceInstance() {
        }
    }
}
