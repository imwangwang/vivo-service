package com.android.server.notification;

import android.app.Notification;
import android.app.admin.DevicePolicyManager;
import android.app.admin.VivoPolicyManagerInternal;
import android.content.ContentValues;
import android.content.Context;
import android.os.Handler;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtFeature;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.notification.ManagedServices;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NotificationBlackListManager {
    private static final String ATTR_CHANNEL_ID = "channel_id";
    private static final String ATTR_ID = "id";
    private static final String ATTR_ITEM_INTERCEPT_VPUSH = "interceptVpush";
    private static final String ATTR_TAG = "tag";
    private static final int INTERNAL_NOTIFICATION_TYPE_PUSH = 1;
    private static final String SERVER_INTERCEPT_LIST = "/data/bbkcore/NotificationIntercept_notification_intercept_1.0.xml";
    private static final String TAG = "NotificationBlackListManager";
    private static final String TAG_INTERCEPT_LIST = "notification_intercept_list";
    private static final String TAG_INTERCEPT_LIST_EXT = "notification_intercept_list_ext";
    private AbsConfigurationManager mAbsConfigurationManager;
    DevicePolicyManager mDpm;
    private ContentValuesList mExternalBlackListRule;
    private final NotificationManagerService mNotificationManagerService;
    private ContentValuesList mRawDataFromServer;
    VivoPolicyManagerInternal mVivoPolicyManagerInternal;
    private static final boolean FEATURE_ENABLED = FtFeature.isFeatureSupport("vivo.opt.notification.blocklist");
    private static final int MY_UID = Process.myUid();
    private static final int MY_PID = Process.myPid();
    private final ArrayMap<String, NotificationServerRule> mNotificationInterceptApps = new ArrayMap<>();
    private final boolean mDefaultValue = false;
    private final boolean mDefaultInterceptVpush = false;
    private boolean mAlreadyObserved = false;
    List<String> mPolicyList = new ArrayList();
    private boolean mIsInCustomMode = false;
    private final Runnable mGetUnifiedConfigRunnable = new Runnable() { // from class: com.android.server.notification.NotificationBlackListManager$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$1();
        }
    };
    private final Handler mNotificationHandler = new Handler(UnifiedConfigThread.getHandler().getLooper());

    public NotificationBlackListManager(Context context, NotificationManagerService notificationManagerService) {
        this.mNotificationManagerService = notificationManagerService;
        this.mDpm = (DevicePolicyManager) context.getSystemService("device_policy");
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mAbsConfigurationManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
        }
    }

    public void onStart() {
        init();
    }

    private void init() {
        this.mNotificationHandler.removeCallbacks(this.mGetUnifiedConfigRunnable);
        this.mNotificationHandler.postDelayed(this.mGetUnifiedConfigRunnable, 80000L);
        if (this.mDpm.getCustomType() > 0) {
            if (this.mDpm.getRestrictionPolicy(null, 326) == 1) {
                this.mIsInCustomMode = true;
                this.mPolicyList = this.mDpm.getRestrictionInfoList(null, 1509);
            }
            this.mVivoPolicyManagerInternal = (VivoPolicyManagerInternal) LocalServices.getService(VivoPolicyManagerInternal.class);
            this.mVivoPolicyManagerInternal.setVivoPolicyListener(new VivoPolicyManagerInternal.VivoPolicyListener() { // from class: com.android.server.notification.NotificationBlackListManager$$ExternalSyntheticLambda3
                public final void onVivoPolicyChanged(int i) {
                    this.f$0.lambda$init$0(i);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$0(int poId) {
        synchronized (this.mNotificationInterceptApps) {
            if (poId == 0 || poId == 326 || poId == 1509) {
                int policy = this.mDpm.getRestrictionPolicy(null, 326);
                if (policy == 1) {
                    this.mIsInCustomMode = true;
                    this.mPolicyList = this.mDpm.getRestrictionInfoList(null, 1509);
                } else {
                    this.mIsInCustomMode = false;
                    this.mPolicyList = null;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "mGetUnifiedConfigRunnable!");
        }
        loadInterceptList();
        registerReceiverIfNeed();
        updateNotification();
    }

    private void loadInterceptList() {
        HashMap<String, ContentValues> valuesMap;
        HashMap<String, ContentValues> valuesMap2;
        synchronized (this.mNotificationInterceptApps) {
            if (this.mAbsConfigurationManager != null) {
                ContentValuesList interceptList = this.mAbsConfigurationManager.getContentValuesList(SERVER_INTERCEPT_LIST, TAG_INTERCEPT_LIST);
                if (interceptList != null && !interceptList.isEmpty() && (valuesMap2 = interceptList.getValues()) != null && !valuesMap2.isEmpty()) {
                    this.mNotificationInterceptApps.clear();
                    valuesMap2.forEach(new BiConsumer() { // from class: com.android.server.notification.NotificationBlackListManager$$ExternalSyntheticLambda0
                        @Override // java.util.function.BiConsumer
                        public final void accept(Object obj, Object obj2) {
                            this.f$0.lambda$loadInterceptList$2((String) obj, (ContentValues) obj2);
                        }
                    });
                }
                this.mRawDataFromServer = interceptList;
                ContentValuesList interceptList2 = this.mAbsConfigurationManager.getContentValuesList(SERVER_INTERCEPT_LIST, TAG_INTERCEPT_LIST_EXT);
                if (interceptList2 != null && !interceptList2.isEmpty() && (valuesMap = interceptList2.getValues()) != null && !valuesMap.isEmpty()) {
                    valuesMap.forEach(new BiConsumer() { // from class: com.android.server.notification.NotificationBlackListManager$$ExternalSyntheticLambda1
                        @Override // java.util.function.BiConsumer
                        public final void accept(Object obj, Object obj2) {
                            this.f$0.lambda$loadInterceptList$3((String) obj, (ContentValues) obj2);
                        }
                    });
                }
                this.mExternalBlackListRule = interceptList2;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadInterceptList$2(String pkg, ContentValues contentValues) {
        if (!TextUtils.isEmpty(pkg)) {
            NotificationServerRule rule = new NotificationServerRule();
            rule.mValue = safeBoolean(contentValues, pkg, false);
            rule.mInterceptVpush = safeBoolean(contentValues, ATTR_ITEM_INTERCEPT_VPUSH, false);
            this.mNotificationInterceptApps.put(pkg, rule);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadInterceptList$3(String pkg, ContentValues contentValues) {
        if (!TextUtils.isEmpty(pkg)) {
            NotificationServerRule rule = new NotificationServerRule();
            rule.externalRule = true;
            rule.ruleEnabled = safeBoolean(contentValues, pkg, false);
            Integer id = contentValues.getAsInteger("id");
            if (id != null) {
                rule.id = id.intValue();
                rule.tag = contentValues.getAsString(ATTR_TAG);
                rule.channelId = contentValues.getAsString(ATTR_CHANNEL_ID);
                this.mNotificationInterceptApps.put(pkg, rule);
            }
        }
    }

    private static boolean safeBoolean(ContentValues contentValues, String key, boolean defValue) {
        Boolean res = contentValues.getAsBoolean(key);
        return res != null ? res.booleanValue() : defValue;
    }

    private void registerReceiverIfNeed() {
        if (this.mAbsConfigurationManager != null && !this.mAlreadyObserved) {
            this.mAbsConfigurationManager.registerObserver(this.mRawDataFromServer, new ConfigurationObserver() { // from class: com.android.server.notification.NotificationBlackListManager.1
                public void onConfigChange(String file, String name) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(NotificationBlackListManager.TAG, "onConfigChange");
                    }
                    NotificationBlackListManager.this.mNotificationHandler.post(NotificationBlackListManager.this.mGetUnifiedConfigRunnable);
                }
            });
            this.mAbsConfigurationManager.registerObserver(this.mExternalBlackListRule, new ConfigurationObserver() { // from class: com.android.server.notification.NotificationBlackListManager.2
                public void onConfigChange(String file, String name) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(NotificationBlackListManager.TAG, "onConfigChange, external rule changed");
                    }
                    NotificationBlackListManager.this.mNotificationHandler.post(NotificationBlackListManager.this.mGetUnifiedConfigRunnable);
                }
            });
            this.mAlreadyObserved = true;
        }
    }

    private void updateNotification() {
        synchronized (this.mNotificationManagerService.mNotificationLock) {
            synchronized (this.mNotificationInterceptApps) {
                cancelAllNotificationsByBlackList(this.mNotificationInterceptApps);
            }
        }
    }

    public boolean isIntercept(String pkg, Notification no, String tag, int id) {
        NotificationServerRule targetRule;
        boolean res = false;
        if (FEATURE_ENABLED && !TextUtils.isEmpty(pkg)) {
            synchronized (this.mNotificationInterceptApps) {
                boolean z = false;
                if (this.mNotificationInterceptApps.containsKey(pkg) && (targetRule = this.mNotificationInterceptApps.get(pkg)) != null) {
                    if (!targetRule.externalRule) {
                        boolean interceptedOnlyCustom = targetRule.mValue;
                        boolean interceptVpush = targetRule.mInterceptVpush;
                        if (no.internalType == 1) {
                            res = interceptVpush;
                        } else {
                            res = !interceptedOnlyCustom || no.isCustomNotification().booleanValue();
                        }
                    } else {
                        boolean interceptedOnlyCustom2 = targetRule.ruleEnabled;
                        res = interceptedOnlyCustom2 && id == targetRule.id && (TextUtils.isEmpty(targetRule.tag) || TextUtils.equals(tag, targetRule.tag)) && (TextUtils.isEmpty(targetRule.channelId) || TextUtils.equals(no.getChannelId(), targetRule.channelId));
                    }
                }
                if (!res && this.mIsInCustomMode) {
                    if ((this.mPolicyList == null || !this.mPolicyList.contains(pkg)) && !pkg.equals(VivoPermissionUtils.OS_PKG)) {
                        z = true;
                    }
                    res = z;
                }
            }
        }
        return res;
    }

    void cancelAllNotificationsByBlackList(ArrayMap<String, NotificationServerRule> blacklist) {
        NotificationServerRule targetRule;
        ArrayList<String> allNotification2Remove = new ArrayList<>();
        ArrayList<NotificationRecord> customNotificationT2Remove = new ArrayList<>();
        int N = this.mNotificationManagerService.mNotificationList.size();
        for (int i = 0; i < N; i++) {
            NotificationRecord tmpRecord = (NotificationRecord) this.mNotificationManagerService.mNotificationList.get(i);
            String tmpPkg = tmpRecord.getSbn().getPackageName();
            Boolean interceptedOnlyCustom = null;
            if (blacklist.containsKey(tmpPkg) && (targetRule = blacklist.get(tmpPkg)) != null) {
                if (!targetRule.externalRule) {
                    interceptedOnlyCustom = Boolean.valueOf(targetRule.mValue);
                }
                if (interceptedOnlyCustom != null) {
                    if (interceptedOnlyCustom.booleanValue()) {
                        if (tmpRecord.getNotification().isCustomNotification().booleanValue()) {
                            customNotificationT2Remove.add(tmpRecord);
                        }
                    } else if (!allNotification2Remove.contains(tmpPkg)) {
                        allNotification2Remove.add(tmpPkg);
                    }
                } else if (targetRule.ruleEnabled && targetRule.id == tmpRecord.getSbn().getId() && ((TextUtils.isEmpty(targetRule.tag) || TextUtils.equals(targetRule.tag, tmpRecord.getSbn().getTag())) && (TextUtils.isEmpty(targetRule.channelId) || TextUtils.equals(targetRule.channelId, tmpRecord.getNotification().getChannelId())))) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(TAG, "external rule matched key = " + tmpRecord.getKey());
                    }
                    customNotificationT2Remove.add(tmpRecord);
                }
            }
        }
        cancelAllNotification(allNotification2Remove);
        cancelCustomNotification(customNotificationT2Remove);
    }

    private void cancelCustomNotification(ArrayList<NotificationRecord> customNotificationToDel) {
        Iterator<NotificationRecord> it = customNotificationToDel.iterator();
        while (it.hasNext()) {
            NotificationRecord r = it.next();
            StatusBarNotification sbn = r.getSbn();
            this.mNotificationManagerService.cancelNotification(MY_UID, MY_PID, sbn.getPackageName(), sbn.getTag(), sbn.getId(), 0, 0, false, sbn.getUser().getIdentifier(), 99, (ManagedServices.ManagedServiceInfo) null);
        }
    }

    private void cancelAllNotification(ArrayList<String> deleteAllPkg) {
        Iterator<String> it = deleteAllPkg.iterator();
        while (it.hasNext()) {
            String pkg = it.next();
            boolean cancelWithPush = this.mNotificationInterceptApps.get(pkg).mInterceptVpush;
            this.mNotificationManagerService.cancelAllNotificationsInt(MY_UID, MY_PID, pkg, (String) null, 0, 0, -1, cancelWithPush ? 99 : 100);
        }
    }

    private static final class NotificationServerRule {
        String channelId;
        boolean externalRule;
        int id;
        boolean mInterceptVpush;
        boolean mValue;
        boolean ruleEnabled;
        String tag;

        private NotificationServerRule() {
        }
    }
}
