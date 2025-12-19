package com.vivo.services.vpivot;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.RemoteException;
import com.vivo.common.utils.VLog;
import vivo.accessibilityenhance.IActivityObserverCompat;

/* loaded from: classes.dex */
public class PivotPackageObserver {
    static final String TAG = "VP_PO";
    IActivityObserverCompat mActivityObserver = new IActivityObserverCompat.Stub() { // from class: com.vivo.services.vpivot.PivotPackageObserver.1
        public void activityResumed(int pid, int uid, ComponentName componentName) throws RemoteException {
            long j = (pid * 100000) + uid;
        }

        public void activityPaused(int pid, int uid, ComponentName componentName) throws RemoteException {
            long j = (pid * 100000) + uid;
        }
    };
    private Context mContext;

    public PivotPackageObserver(Context context) {
        this.mContext = context;
    }

    public void registerActivityObserver() {
        if (this.mContext == null) {
            return;
        }
        try {
            ActivityManager.getService().registerActivityObserverCompat(this.mActivityObserver);
        } catch (Exception e) {
            VLog.d(TAG, "Failure regiester observer", e);
        }
    }
}
