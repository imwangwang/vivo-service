package com.android.server.pm;

import android.content.IntentFilter;
import android.content.pm.SigningDetails;
import android.os.Binder;
import android.os.Handler;
import android.os.SystemProperties;
import android.pm.VivoPmsConfig;
import android.util.ArrayMap;
import com.android.internal.pm.parsing.pkg.AndroidPackageInternal;
import com.android.internal.pm.pkg.component.ParsedActivity;
import com.android.internal.pm.pkg.component.ParsedIntentInfo;
import com.android.internal.pm.pkg.component.ParsedProvider;
import com.android.internal.util.ArrayUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.pm.pkg.AndroidPackage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoCustomAppsHelper {
    private static final String RE_ADDED_ACTIVITY = "/data/system/re_added_activity.list";
    private static final String TAG = "VivoCAH";
    public static final boolean UNINSTALL_FEATURE_ENABLE = "yes".equals(SystemProperties.get("ro.vivo.uninstallable.in.launcher.support", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private final Handler mHandler;
    private final PackageManagerService mPms;
    private final VivoPmsUtils mVivoPmsUtils;
    final ArrayMap<String, String> mSplitBaseAppsMap = new ArrayMap<>();
    final ArrayList<String> mHideAppsIconList = new ArrayList<>();
    final ArrayList<String> mHideActivityList = new ArrayList<>();
    final ArrayList<String> mReAddedActivityList = new ArrayList<>();
    final ArrayList<String> mInstallBlackList = new ArrayList<>();
    final ArrayList<String> mInstallBlackAuthority = new ArrayList<>();

    VivoCustomAppsHelper(PackageManagerService pms, VivoPmsUtils pmsUtils, Handler handler) {
        this.mPms = pms;
        this.mVivoPmsUtils = pmsUtils;
        this.mHandler = handler;
        this.mHideAppsIconList.addAll(VivoPmsConfig.getInstance().getHideAppsIconList());
        this.mSplitBaseAppsMap.putAll(VivoPmsConfig.getInstance().getSplitBaseAppsMap());
        this.mReAddedActivityList.addAll(VivoIoUtils.readFileLineList(RE_ADDED_ACTIVITY, PackageManagerService.DEBUG_FOR_FB_APL, "ReAddedActivity"));
        this.mInstallBlackList.addAll(VivoPmsConfig.getInstance().getInstallBlackList());
        this.mInstallBlackAuthority.addAll(VivoPmsConfig.getInstance().getInstallBlackAuthority());
    }

    void disableBaseAppIfFullAppInstalled(AndroidPackage pkg) {
        String packageName = pkg.getPackageName();
        if (this.mSplitBaseAppsMap.containsKey(packageName) && pkg.isSystem()) {
            int[] userIds = this.mPms.mUserManager.getUserIds();
            PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
            for (int userId : userIds) {
                if (ps.getInstalled(userId)) {
                    try {
                        this.mPms.mIPackageManager.setApplicationEnabledSetting(this.mSplitBaseAppsMap.get(packageName), 2, 0, userId, "android-VCAH");
                    } catch (Exception e) {
                        VSlog.e(TAG, "disable " + this.mSplitBaseAppsMap.get(packageName) + " failed！", e);
                    }
                }
            }
        }
    }

    void enableBaseAppIfFullAppDeleted(String packageName, int userId) {
        if (this.mSplitBaseAppsMap.containsKey(packageName)) {
            PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
            int[] userIds = this.mPms.mUserManager.getUserIds();
            for (int user : userIds) {
                if (ps == null || !ps.getInstalled(user)) {
                    try {
                        this.mPms.mIPackageManager.setApplicationEnabledSetting(this.mSplitBaseAppsMap.get(packageName), 1, 0, user, "android-VCAH");
                    } catch (Exception e) {
                        VSlog.e(TAG, "enable " + this.mSplitBaseAppsMap.get(packageName) + " failed！", e);
                    }
                }
            }
        }
    }

    public void enableBaseAppIfNeed(int userHandle) {
        for (String fullApp : this.mSplitBaseAppsMap.keySet()) {
            PackageSetting fullPs = this.mPms.mSettings.getPackageLPr(fullApp);
            if (fullPs == null || !fullPs.getInstalled(userHandle)) {
                PackageSetting basePs = this.mPms.mSettings.getPackageLPr(this.mSplitBaseAppsMap.get(fullApp));
                if (basePs != null) {
                    basePs.setEnabled(1, userHandle, "android-VCAH");
                }
            }
        }
    }

    void hideAppIconIfNeedLP(final AndroidPackage pkg, boolean forceRm) {
        if (this.mHideAppsIconList.contains(pkg.getPackageName())) {
            List<ParsedActivity> activities = pkg.getActivities();
            ArrayList<String> componentChanged = new ArrayList<>();
            for (ParsedActivity activity : activities) {
                List<ParsedIntentInfo> intents = activity.getIntents();
                for (ParsedIntentInfo parsedIntentInfo : intents) {
                    IntentFilter filter = parsedIntentInfo.getIntentFilter();
                    if (filter.hasCategory("android.intent.category.LAUNCHER") && filter.hasAction("android.intent.action.MAIN") && (forceRm || !this.mReAddedActivityList.contains(activity.getClassName()))) {
                        filter.removeCategory("android.intent.category.LAUNCHER");
                        String componentName = activity.getClassName();
                        componentChanged.add(componentName);
                        if (PackageManagerService.DEBUG) {
                            VSlog.d(TAG, "rm catl for " + componentName + ",cUid:" + Binder.getCallingUid() + ",cPid:" + Binder.getCallingPid());
                        }
                    }
                }
            }
            if (!ArrayUtils.isEmpty(componentChanged)) {
                this.mHideActivityList.addAll(componentChanged);
                this.mReAddedActivityList.removeAll(componentChanged);
                this.mHandler.post(new Runnable() { // from class: com.android.server.pm.VivoCustomAppsHelper$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() throws Exception {
                        this.f$0.lambda$hideAppIconIfNeedLP$0(pkg);
                    }
                });
                if (this.mPms.isSystemReady()) {
                    this.mPms.sendPackageChangedBroadcast(this.mPms.snapshotComputer(), pkg.getPackageName(), true, componentChanged, pkg.getUid(), "hideAppIcon");
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hideAppIconIfNeedLP$0(AndroidPackage pkg) throws Exception {
        VivoIoUtils.writePackageNameListToFile(RE_ADDED_ACTIVITY, this.mReAddedActivityList, pkg.getPackageName(), false);
    }

    void addAppIconLP(String packageName) {
        if (this.mHideAppsIconList.contains(packageName)) {
            PackageSetting ps = this.mPms.mSettings.getPackageLPr(packageName);
            if (ps != null && ps.getPkg() != null) {
                final AndroidPackageInternal pkg = ps.getPkg();
                List<ParsedActivity> activities = pkg.getActivities();
                ArrayList<String> componentChanged = new ArrayList<>();
                for (ParsedActivity activity : activities) {
                    String componentName = activity.getClassName();
                    if (this.mHideActivityList.contains(componentName)) {
                        List<ParsedIntentInfo> intents = activity.getIntents();
                        Iterator<ParsedIntentInfo> it = intents.iterator();
                        while (true) {
                            if (it.hasNext()) {
                                ParsedIntentInfo parsedIntentInfo = it.next();
                                IntentFilter filter = parsedIntentInfo.getIntentFilter();
                                if (filter.hasAction("android.intent.action.MAIN") && !filter.hasCategory("android.intent.category.LAUNCHER")) {
                                    filter.addCategory("android.intent.category.LAUNCHER");
                                    componentChanged.add(componentName);
                                    if (PackageManagerService.DEBUG) {
                                        VSlog.d(TAG, "readd catl for " + componentName + ",cUid:" + Binder.getCallingUid() + ",cPid:" + Binder.getCallingPid());
                                    }
                                }
                            }
                        }
                    }
                }
                if (!ArrayUtils.isEmpty(componentChanged)) {
                    this.mReAddedActivityList.addAll(componentChanged);
                    this.mHandler.post(new Runnable() { // from class: com.android.server.pm.VivoCustomAppsHelper$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() throws Exception {
                            this.f$0.lambda$addAppIconLP$1(pkg);
                        }
                    });
                    this.mHideActivityList.removeAll(componentChanged);
                    this.mPms.sendPackageChangedBroadcast(this.mPms.snapshotComputer(), packageName, true, componentChanged, ps.getAppId(), "addAppIcon");
                    return;
                }
                return;
            }
            return;
        }
        VSlog.w(TAG, "It can't aI:" + packageName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addAppIconLP$1(AndroidPackage pkg) throws Exception {
        VivoIoUtils.writePackageNameListToFile(RE_ADDED_ACTIVITY, this.mReAddedActivityList, pkg.getPackageName(), false);
    }

    void hideAppIconLP(String packageName) {
        if (this.mHideAppsIconList.contains(packageName)) {
            VSlog.i(TAG, "hailp:" + packageName);
            hideAppIconIfNeedLP((AndroidPackage) this.mPms.mPackages.get(packageName), true);
        } else {
            VSlog.w(TAG, "It can't hI:" + packageName);
        }
    }

    boolean interceptPackageInstall(String packageName, SigningDetails signingDetails) {
        if (this.mInstallBlackList.contains(packageName)) {
            return !VivoIoUtils.isSystemSignedLPr(this.mPms, signingDetails);
        }
        return false;
    }

    boolean interceptPackageInstallForAuthority(AndroidPackage pkg, SigningDetails signingDetails) {
        if (pkg != null && !VivoIoUtils.isSystemSignedLPr(this.mPms, signingDetails)) {
            List<ParsedProvider> providers = pkg.getProviders();
            if (!ArrayUtils.isEmpty(providers)) {
                for (ParsedProvider provider : providers) {
                    if (provider.getAuthority() != null) {
                        String[] names = provider.getAuthority().split(";");
                        for (String str : names) {
                            if (this.mInstallBlackAuthority.contains(str)) {
                                return true;
                            }
                        }
                    }
                }
                return false;
            }
            return false;
        }
        return false;
    }
}
