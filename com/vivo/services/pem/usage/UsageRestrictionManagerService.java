package com.vivo.services.pem.usage;

import android.app.usage.AppStandbyInfo;
import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Messenger;
import android.os.RemoteException;
import com.android.server.LocalServices;
import com.vivo.pem.usage.IUsageRestrictionManager;
import com.vivo.server.pem.usage.UsageRestrictionManager;
import com.vivo.server.pem.usage.UsageRestrictionManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UsageRestrictionManagerService extends IUsageRestrictionManager.Stub {
    private static final boolean DEBUG = false;
    private static final String TAG = "UsageRestrictionManagerService";
    private final UsageRestrictionManager mURManager;

    public UsageRestrictionManagerService(Context context) {
        this.mURManager = new UsageRestrictionManager(context);
        LocalServices.addService(UsageRestrictionManagerInternal.class, this.mURManager);
        VSlog.d(TAG, "starting");
    }

    public Messenger getUsageRestrictionMessenger() throws SecurityException, RemoteException {
        enforcePermission();
        return this.mURManager.getURMessenger();
    }

    public void setAppStandbyBucket(String packageName, int bucket, int userId, int reason) throws SecurityException, RemoteException {
        enforcePermission();
        this.mURManager.setAppStandbyBucket(packageName, bucket, userId, reason);
    }

    public void setAppStandbyBuckets(Bundle appBuckets, int userId, int reason) throws SecurityException, RemoteException {
        enforcePermission();
        appBuckets.getParcelableArrayList("buckets", AppStandbyInfo.class);
    }

    private void enforcePermission() throws SecurityException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException();
        }
    }
}
