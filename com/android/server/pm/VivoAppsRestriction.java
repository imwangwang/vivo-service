package com.android.server.pm;

import android.app.ActivityManager;
import android.content.AsyncQueryHandler;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.IPackageDeleteObserver2;
import android.content.pm.PackageInfo;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.ArrayMap;
import android.util.Pair;
import com.android.server.pm.pkg.AndroidPackage;
import java.io.File;
import java.util.ArrayList;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoAppsRestriction {
    private static final String APP_NAME = "appName";
    private static final String FAMILY_CARE_PKG_NAME = "com.vivo.familycare.local";
    private static final String FLAG = "flag";
    private static final String HEALTH_INSTALL_SUPPORT = "health_install_support";
    private static final String HEALTH_UNINSTALL_SUPPORT = "health_uninstall_support";
    private static final int INSTALL_TOKEN = 200;
    private static final String META_APP_MANAGER_SUPPORT = "com.vivo.familycare.local.app_manager_support";
    private static final String NOTIFY_TIME = "notifyTime";
    private static final String PACKAGE_NAME = "packageName";
    private static final String SESSION_ID = "sessionId";
    private static final String TAG = "VivoAppsRestriction";
    private static final String TYPE = "type";
    private static final int TYPE_INSTALL = 1;
    private static final int TYPE_UNINSTALL = 2;
    private static final int UNINSTALL_TOKEN = 201;
    private static final String USER_ID = "userId";
    public static final ArrayList<String> mDeleteFlagsWhitelist;
    private final Context mContext;
    private final Handler mHandler;
    private final PackageManagerService mPms;
    private AsyncQueryHandler mQueryHandler;
    private final ContentResolver mResolver;
    private static final Uri CONTENT_URI = Uri.parse("content://com.vivo.familycare.local.TimeManagerAppProvider/app_restriction_events");
    private static final ArrayList<String> mUninstallWhitelist = new ArrayList<>();
    private final ArrayMap<Integer, Boolean> mInstallRestrictionMap = new ArrayMap<>();
    private final ArrayMap<Integer, Boolean> mUninstallRestrictionMap = new ArrayMap<>();
    private final ArrayMap<DeletePackageInfo, IPackageDeleteObserver2> mDeleteObserverMap = new ArrayMap<>();
    private final Object mLock = new Object();

    static {
        mUninstallWhitelist.add("com.bbk.launcher2");
        mUninstallWhitelist.add(FAMILY_CARE_PKG_NAME);
        mUninstallWhitelist.add("com.iqoo.secure");
        mDeleteFlagsWhitelist = new ArrayList<>();
        mDeleteFlagsWhitelist.add("com.android.packageinstaller");
        mDeleteFlagsWhitelist.add("com.bbk.launcher2");
        mDeleteFlagsWhitelist.add("com.bbk.scene.launcher.theme");
        mDeleteFlagsWhitelist.add("com.android.launcher3");
        mDeleteFlagsWhitelist.add("com.android.settings");
        mDeleteFlagsWhitelist.add(FAMILY_CARE_PKG_NAME);
    }

    private class DeletePackageInfo {
        public String mPackageName;
        public int mUserId;

        public DeletePackageInfo(String packageName, int userId) {
            this.mPackageName = packageName;
            this.mUserId = userId;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof DeletePackageInfo)) {
                return false;
            }
            DeletePackageInfo dInfo = (DeletePackageInfo) obj;
            return this.mPackageName != null && this.mPackageName.equals(dInfo.mPackageName) && dInfo.mUserId == this.mUserId;
        }

        public String toString() {
            return "packgeName:" + this.mPackageName + ",userId;" + this.mUserId;
        }

        public int hashCode() {
            return Objects.hash(this.mPackageName, Integer.valueOf(this.mUserId));
        }
    }

    public VivoAppsRestriction(Context context, PackageManagerService pms, Handler handler) {
        this.mContext = context;
        this.mPms = pms;
        this.mResolver = context.getContentResolver();
        this.mHandler = handler;
        SystemProperties.set("persist.vivo.apps.restriction", "yes");
    }

    public void systemReady() {
        this.mQueryHandler = new AsyncQueryHandler(this.mResolver) { // from class: com.android.server.pm.VivoAppsRestriction.1
            @Override // android.content.AsyncQueryHandler
            protected void onInsertComplete(int key, Object cookie, Uri uri) {
                if (PackageManagerService.DEBUG_FOR_FB_APL) {
                    VSlog.d(VivoAppsRestriction.TAG, "onInsertComplete:" + key);
                }
            }
        };
        initObserver(this.mHandler);
    }

    private void initObserver(Handler handler) {
        ContentObserver observer = new ContentObserver(handler) { // from class: com.android.server.pm.VivoAppsRestriction.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoAppsRestriction.this.updateRestriction();
            }
        };
        this.mResolver.registerContentObserver(Settings.Secure.getUriFor(HEALTH_INSTALL_SUPPORT), false, observer, -1);
        this.mResolver.registerContentObserver(Settings.Secure.getUriFor(HEALTH_UNINSTALL_SUPPORT), false, observer, -1);
        updateRestriction();
    }

    public void updateRestriction() {
        synchronized (this.mLock) {
            for (int user : this.mPms.mUserManager.getUserIds()) {
                boolean z = true;
                this.mInstallRestrictionMap.put(Integer.valueOf(user), Boolean.valueOf(Settings.Secure.getIntForUser(this.mResolver, HEALTH_INSTALL_SUPPORT, 1, user) == 0));
                ArrayMap<Integer, Boolean> arrayMap = this.mUninstallRestrictionMap;
                Integer numValueOf = Integer.valueOf(user);
                if (Settings.Secure.getIntForUser(this.mResolver, HEALTH_UNINSTALL_SUPPORT, 1, user) != 0) {
                    z = false;
                }
                arrayMap.put(numValueOf, Boolean.valueOf(z));
            }
        }
    }

    public boolean isInstallRestriction(int userId) {
        boolean z = false;
        if (!isAppsRestrictionSurpport()) {
            return false;
        }
        int userId2 = getUserId(userId);
        synchronized (this.mLock) {
            Boolean restriction = this.mInstallRestrictionMap.get(Integer.valueOf(userId2));
            if (restriction != null && restriction.booleanValue()) {
                z = true;
            }
        }
        return z;
    }

    private int getUserId(int userId) {
        if (userId == -1) {
            return ActivityManager.getCurrentUser();
        }
        if (userId == 999) {
            return 0;
        }
        return userId;
    }

    public boolean isUninstallRestriction(int userId) {
        boolean z = false;
        if (!isAppsRestrictionSurpport()) {
            return false;
        }
        int userId2 = getUserId(userId);
        synchronized (this.mLock) {
            Boolean restriction = this.mUninstallRestrictionMap.get(Integer.valueOf(userId2));
            if (restriction != null && restriction.booleanValue()) {
                z = true;
            }
        }
        return z;
    }

    private boolean isAppsRestrictionSurpport() {
        PackageManagerTracedLock packageManagerTracedLock = this.mPms.mLock;
        PackageManagerService.boostPriorityForLockedSection();
        synchronized (packageManagerTracedLock) {
            try {
                AndroidPackage pkg = (AndroidPackage) this.mPms.mPackages.get(FAMILY_CARE_PKG_NAME);
                boolean z = false;
                if (pkg == null) {
                    PackageManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                Bundle metaData = pkg.getMetaData();
                if (metaData != null && metaData.getBoolean(META_APP_MANAGER_SUPPORT, false)) {
                    z = true;
                }
                PackageManagerService.resetPriorityAfterLockedSection();
                return z;
            } catch (Throwable th) {
                PackageManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void notifyInstallBehavior(int sessionId, File apkFile, int userId) throws Resources.NotFoundException {
        ContentValues contentValue = new ContentValues();
        contentValue.put("type", (Integer) 1);
        contentValue.put(SESSION_ID, Integer.valueOf(sessionId));
        Pair<String, String> appName = parseAppName(apkFile);
        if (appName != null) {
            contentValue.put("packageName", (String) appName.first);
            contentValue.put(APP_NAME, (String) appName.second);
        }
        contentValue.put(NOTIFY_TIME, Long.valueOf(System.currentTimeMillis()));
        this.mQueryHandler.startInsert(200, null, resolveUri(userId), contentValue);
        VSlog.d(TAG, "health Install:" + sessionId);
    }

    private Uri resolveUri(int userId) {
        int finalUserId;
        if (userId == 0 || userId == 999) {
            return CONTENT_URI;
        }
        int currentUser = ActivityManager.getCurrentUser();
        if (currentUser == userId || userId == -1) {
            finalUserId = currentUser;
        } else if (this.mPms.mUserManager.isProfile(userId)) {
            finalUserId = this.mPms.mUserManager.getProfileParentId(userId);
        } else {
            finalUserId = userId;
        }
        return ContentProvider.maybeAddUserId(CONTENT_URI, finalUserId);
    }

    private Pair<String, String> parseAppName(File apkFile) throws Resources.NotFoundException {
        String archiveFilePath;
        PackageInfo pInfo;
        if (apkFile == null || (pInfo = this.mContext.getPackageManager().getPackageArchiveInfo((archiveFilePath = apkFile.getAbsolutePath()), 0)) == null) {
            return null;
        }
        AssetManager assetManager = null;
        try {
            try {
                Resources pRes = this.mContext.getResources();
                assetManager = new AssetManager();
                assetManager.addAssetPath(archiveFilePath);
                Resources res = new Resources(assetManager, pRes.getDisplayMetrics(), pRes.getConfiguration());
                CharSequence label = null;
                if (pInfo.applicationInfo.labelRes != 0) {
                    try {
                        label = res.getText(pInfo.applicationInfo.labelRes);
                    } catch (Resources.NotFoundException e) {
                    }
                }
                if (label == null) {
                    label = pInfo.applicationInfo.nonLocalizedLabel != null ? pInfo.applicationInfo.nonLocalizedLabel : pInfo.applicationInfo.packageName;
                }
                Pair<String, String> pair = new Pair<>(pInfo.applicationInfo.packageName, label.toString());
                assetManager.close();
                return pair;
            } catch (Exception e2) {
                VSlog.e(TAG, "parseAppName ex:" + e2.getMessage());
                if (assetManager == null) {
                    return null;
                }
                assetManager.close();
                return null;
            }
        } catch (Throwable th) {
            if (assetManager != null) {
                assetManager.close();
            }
            throw th;
        }
    }

    public void notifyUninstallBehavior(String pkgName, int flag, int userId, IPackageDeleteObserver2 observer) {
        ContentValues contentValue = new ContentValues();
        contentValue.put("type", (Integer) 2);
        contentValue.put("packageName", pkgName);
        contentValue.put("flag", Integer.valueOf(flag));
        contentValue.put(USER_ID, Integer.valueOf(userId));
        contentValue.put(NOTIFY_TIME, Long.valueOf(System.currentTimeMillis()));
        this.mQueryHandler.startInsert(201, null, resolveUri(userId), contentValue);
        VSlog.d(TAG, "health uninstall:" + pkgName + ",user:" + userId + ",observer:" + observer);
        synchronized (this.mLock) {
            this.mDeleteObserverMap.put(new DeletePackageInfo(pkgName, userId), observer);
        }
    }

    public void notifyDeleteObserver(String pkName, int userId, int result, String msg) {
        synchronized (this.mLock) {
            DeletePackageInfo dInfo = new DeletePackageInfo(pkName, userId);
            IPackageDeleteObserver2 observer = this.mDeleteObserverMap.get(dInfo);
            VSlog.d(TAG, pkName + ",user:" + userId + ",observer:" + observer);
            if (observer != null) {
                try {
                    this.mDeleteObserverMap.remove(dInfo);
                    observer.onPackageDeleted(pkName, result, msg);
                } catch (RemoteException re) {
                    VSlog.d(TAG, "notifyDeleteObserver:" + re.getMessage());
                }
            }
        }
    }

    public boolean isUninstallWhiteListApp(int callingUid) {
        String pkgName = this.mPms.snapshotComputer().getNameForUid(callingUid);
        return mUninstallWhitelist.contains(pkgName);
    }
}
