package com.android.server.uri;

import android.content.ClipboardManager;
import android.content.Context;
import android.os.IBinder;
import android.os.IUserManager;
import android.os.ServiceManager;
import android.util.ArraySet;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUriGrantsManagerServiceImpl implements IVivoUriGrantsManagerService {
    static final String TAG = "VivoUriGrantsManagerServiceImpl";
    private static Set<String> specialPackageForSystemUidPkg;
    private static Set<String> specialProviderForSystemUidPkg = new ArraySet();
    private ClipboardManager mClipboardManager;
    private Context mContext;
    private IUserManager mUserManager = null;
    private int mXSpaceUserId = 0;

    public void setContext(Context context) {
        this.mContext = context;
    }

    static {
        specialProviderForSystemUidPkg.add("com.android.settings.fileprovider");
        specialProviderForSystemUidPkg.add("com.vivo.smartshot.sharefileprovider");
        specialProviderForSystemUidPkg.add("com.vivo.assistant.upgrade");
        specialProviderForSystemUidPkg.add("com.iqoo.engineermode.provider");
        specialProviderForSystemUidPkg.add("com.vivo.assistant.share");
        specialProviderForSystemUidPkg.add("com.android.bbklog.fileprovider");
        specialProviderForSystemUidPkg.add("com.vivo.anywherecontrol.fileprovider");
        specialProviderForSystemUidPkg.add("com.vivo.ai.gptagent.fileprovider");
        specialPackageForSystemUidPkg = new ArraySet();
        specialPackageForSystemUidPkg.add("com.vivo.smartshot");
    }

    public boolean isSpecialProviderForSystemUidPkg(String authority) {
        if (authority == null || !specialProviderForSystemUidPkg.contains(authority)) {
            return false;
        }
        return true;
    }

    public boolean isSpecialPackageForSystemUidPkg(String packageName) {
        if (packageName == null || !specialPackageForSystemUidPkg.contains(packageName)) {
            return false;
        }
        return true;
    }

    public boolean checkSupClipboardUri(int callingUid, String cpiAuth) {
        if (this.mClipboardManager != null) {
            return this.mClipboardManager.checkSupClipboardUri(callingUid, cpiAuth);
        }
        if (this.mContext == null) {
            return false;
        }
        this.mClipboardManager = (ClipboardManager) this.mContext.getSystemService(ClipboardManager.class);
        if (this.mClipboardManager != null) {
            return this.mClipboardManager.checkSupClipboardUri(callingUid, cpiAuth);
        }
        return false;
    }

    private void init() {
        if (this.mUserManager == null) {
            IBinder b = ServiceManager.getService("user");
            this.mUserManager = IUserManager.Stub.asInterface(b);
        }
        try {
            if (this.mUserManager != null) {
                int[] userIds = this.mUserManager.getVisibleUsers();
                for (int userId : userIds) {
                    if (userId == 666) {
                        this.mXSpaceUserId = userId;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            VSlog.e(TAG, "ums getUserId error");
        }
    }

    public boolean isXSpaceUserExist() {
        boolean z;
        synchronized (VivoUriGrantsManagerServiceImpl.class) {
            init();
            z = this.mXSpaceUserId == 666;
        }
        return z;
    }
}
