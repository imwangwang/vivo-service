package com.android.server.am;

import android.app.AppGlobals;
import android.content.pm.ProviderInfo;
import android.os.RemoteException;
import android.os.UserHandle;
import com.android.server.wm.VivoCloneAppManagerServiceImpl;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoContentProviderHelperImpl implements IVivoContentProviderHelper {
    private static final String TAG = "VivoContentProviderHelperImpl";
    private ArrayList<String> mNotExistProviderListCloneUser = new ArrayList<>();
    private final Object mProviderLockCloneUser = new Object();
    private VivoCloneAppManagerServiceImpl mVivoCloneAppManagerService = VivoCloneAppManagerServiceImpl.getInstance();

    public boolean isNotExistProviderCloneUser(String packageName, String providerName) {
        synchronized (this.mProviderLockCloneUser) {
            if (this.mNotExistProviderListCloneUser.contains(packageName)) {
                VSlog.w(TAG, "mNotExistProviderListCloneUser have provider " + providerName);
                return true;
            }
            try {
                if (AppGlobals.getPackageManager().isPackageAvailable(packageName, 999)) {
                    return false;
                }
                VSlog.w(TAG, "CloneUser not exist provider " + providerName);
                this.mNotExistProviderListCloneUser.add(packageName);
                return true;
            } catch (RemoteException e) {
                VSlog.w(TAG, "providerName:" + providerName + " RemoteException :" + e);
                return true;
            }
        }
    }

    public void removeNotExistProviderCloneUser(String packageName) {
        synchronized (this.mProviderLockCloneUser) {
            VSlog.w(TAG, "removeNotExistProviderCloneUser packageName " + packageName);
            if (this.mNotExistProviderListCloneUser.contains(packageName)) {
                this.mNotExistProviderListCloneUser.remove(packageName);
                VSlog.w(TAG, "mNotExistProviderListCloneUser remove " + packageName);
            }
        }
    }

    public int maybeChangeUserIdForDoubleInstance(String authority, String providerPkgName, String callingPkg, int callingUid, int userId) {
        int calledUserId;
        if (!isNeedChangeUserIdForDoubleInstance(callingPkg, callingUid, userId) && !"com.tencent.mobileqq.fileprovider".equals(authority)) {
            return userId;
        }
        if (providerPkgName == null) {
            providerPkgName = ensureProviderPkgNameIfNeeded(authority, userId);
        }
        if (!callingPkg.equals(providerPkgName) && isPackageAvailableForDoubleInstance(providerPkgName) && (calledUserId = this.mVivoCloneAppManagerService.getCallingRelation(callingPkg, providerPkgName, false)) != -10000) {
            return calledUserId;
        }
        return userId;
    }

    public boolean isNeedChangeUserIdForDoubleInstance(String callingPkg, int callingUid, int userId) {
        if ("com.tencent.mobileqq".equals(callingPkg) || "com.tencent.mm".equals(callingPkg)) {
            return isNotCrossUserForDoubleInstance(callingUid, userId);
        }
        return false;
    }

    private boolean isNotCrossUserForDoubleInstance(int callingUid, int userId) {
        int callingUserId = UserHandle.getUserId(callingUid);
        return !(callingUserId == 0 || callingUserId == 999) || callingUserId == userId;
    }

    private String ensureProviderPkgNameIfNeeded(String authority, int userId) {
        try {
            ProviderInfo pi = AppGlobals.getPackageManager().resolveContentProvider(authority, 0L, userId);
            if (pi != null) {
                return pi.packageName;
            }
            return null;
        } catch (RemoteException e) {
            return null;
        }
    }

    private boolean isPackageAvailableForDoubleInstance(String packageName) {
        if (packageName == null) {
            return false;
        }
        try {
            return AppGlobals.getPackageManager().isPackageAvailable(packageName, 999);
        } catch (Exception e) {
            return false;
        }
    }
}
