package com.android.server.notification;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import com.android.server.UnifiedConfigThread;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NotificationIntelligentFilterManager {
    private static final String ACTION_UNIFIED_CONFIG_UPDATE = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_NotificationIntelligentFilter";
    private static final int INDEX_CHANNEL = 2;
    private static final int INDEX_ID = 1;
    private static final int INDEX_IMPORTANCE = 3;
    private static final int INDEX_PACKAGE_NAME = 0;
    static final int SHOULD_USE_CLASSIFY_RESULT = -101;
    private static final String TAG = "NotificationIntelligentFilterManager";
    private static final String UNIFIED_CONFIG_URI = "content://com.vivo.abe.unifiedconfig.provider/configs";
    private static final String XML_NAME_CHANNEL = "channelId";
    private static final String XML_NAME_ID = "notificationId";
    private static final String XML_NAME_IMPORTANCE = "importance";
    private static final String XML_NAME_PACKAGE_NAME = "packageName";
    private static final String XML_NAME_RULE = "rule";
    private static final String XML_ROOT_NAME = "NotificationIntelligentFilter";
    private final Context mContext;
    private final Object mSynLock = new Object();
    private final BroadcastReceiver unifiedConfigReceiver = new BroadcastReceiver() { // from class: com.android.server.notification.NotificationIntelligentFilterManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (NotificationIntelligentFilterManager.ACTION_UNIFIED_CONFIG_UPDATE.equals(intent.getAction())) {
                NotificationIntelligentFilterManager.this.mNotificationFilterHandler.removeCallbacks(NotificationIntelligentFilterManager.this.getUnifiedConfigRunnable);
                NotificationIntelligentFilterManager.this.mNotificationFilterHandler.postDelayed(NotificationIntelligentFilterManager.this.getUnifiedConfigRunnable, 60000L);
            }
        }
    };
    private final Runnable getUnifiedConfigRunnable = new Runnable() { // from class: com.android.server.notification.NotificationIntelligentFilterManager$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() throws XmlPullParserException, IOException {
            this.f$0.lambda$new$0();
        }
    };
    private List<FilterItem> mFilterRules = new ArrayList();
    private final Handler mNotificationFilterHandler = UnifiedConfigThread.getHandler();

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() throws XmlPullParserException, IOException {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "getUnifiedConfigRunnable");
        }
        getUnifiedConfig(XML_ROOT_NAME, "1", "1.0", XML_ROOT_NAME);
    }

    NotificationIntelligentFilterManager(Context context) {
        this.mContext = context;
        this.mNotificationFilterHandler.postDelayed(new NotificationIntelligentFilterManager$$ExternalSyntheticLambda1(this), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initFilterList() {
        this.mNotificationFilterHandler.removeCallbacks(this.getUnifiedConfigRunnable);
        this.mNotificationFilterHandler.postDelayed(this.getUnifiedConfigRunnable, 80000L);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:21:0x0074  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void parseDataFromXml(java.lang.String r14) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        /*
            Method dump skipped, instructions count: 462
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.NotificationIntelligentFilterManager.parseDataFromXml(java.lang.String):void");
    }

    private boolean isRuleValid(String[] xmlData) throws NumberFormatException {
        if (TextUtils.isEmpty(xmlData[0]) || TextUtils.isEmpty(xmlData[3])) {
            return false;
        }
        try {
            Integer.parseInt(xmlData[3]);
            if (xmlData[1] == null) {
                xmlData[1] = "";
            }
            if (xmlData[2] == null) {
                xmlData[2] = "";
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    boolean isNotificationNoNeedClassify(String packageName) {
        return checkHasRuleForPackage(packageName);
    }

    int getTargetNotificationImportance(StatusBarNotification statusBarNotification) {
        int result = -101;
        String packageName = statusBarNotification.getPackageName();
        if (checkHasRuleForPackage(packageName)) {
            synchronized (this.mSynLock) {
                List<FilterItem> tempRules = getAllPackageRules(packageName);
                result = findFittestRule(tempRules, statusBarNotification).mImportance;
            }
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "NotificationIntelligentFilter found result = " + result);
            }
        }
        return result;
    }

    private FilterItem findFittestRule(List<FilterItem> fromList, StatusBarNotification sbn) {
        FilterItem result = new FilterItem("", "", "", -101);
        String notificationId = String.valueOf(sbn.getId());
        String channelId = sbn.getNotification().getChannelId();
        for (FilterItem item : fromList) {
            if (item.mNotificationId.equals(notificationId) && (item.mChannelId.equals("") || item.mChannelId.equals(channelId))) {
                result = item;
                break;
            }
        }
        if (result.mImportance == -101 && !"miscellaneous".equals(channelId)) {
            Iterator<FilterItem> it = fromList.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                FilterItem item2 = it.next();
                if (item2.mChannelId.equals(channelId) && item2.mNotificationId.equals("")) {
                    result = item2;
                    break;
                }
            }
        }
        if (result.mImportance == -101) {
            for (FilterItem item3 : fromList) {
                if (TextUtils.isEmpty(item3.mChannelId) && TextUtils.isEmpty(item3.mNotificationId)) {
                    return item3;
                }
            }
            return result;
        }
        return result;
    }

    private List<FilterItem> getAllPackageRules(String packageName) {
        List<FilterItem> filterRulesForTargetPak = new ArrayList<>();
        for (FilterItem item : this.mFilterRules) {
            if (item.mPackageName.equals(packageName)) {
                filterRulesForTargetPak.add(item);
            }
        }
        return filterRulesForTargetPak;
    }

    private boolean checkHasRuleForPackage(String packageName) {
        boolean result = false;
        synchronized (this.mSynLock) {
            Iterator<FilterItem> it = this.mFilterRules.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                FilterItem i = it.next();
                if (i.mPackageName.equals(packageName)) {
                    result = true;
                    break;
                }
            }
        }
        return result;
    }

    public void onStart() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ACTION_UNIFIED_CONFIG_UPDATE);
        this.mContext.registerReceiver(this.unifiedConfigReceiver, intentFilter, 2);
        this.mNotificationFilterHandler.postDelayed(new NotificationIntelligentFilterManager$$ExternalSyntheticLambda1(this), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    private boolean getUnifiedConfig(String moduleName, String type, String version, String identifier) throws XmlPullParserException, IOException {
        ContentResolver contentResolver = this.mContext.getContentResolver();
        String[] selectionArgs = {moduleName, type, version, identifier};
        byte[] fileContent = null;
        try {
            Cursor cursor = contentResolver.query(Uri.parse("content://com.vivo.abe.unifiedconfig.provider/configs"), null, null, selectionArgs, null);
            if (cursor != null) {
                try {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            fileContent = cursor.getBlob(cursor.getColumnIndex("filecontent"));
                            cursor.moveToNext();
                        }
                    } else if (NotificationManagerService.DBG) {
                        VSlog.d(TAG, "no data!");
                    }
                } finally {
                }
            }
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            VSlog.e(TAG, "open database error! " + e.fillInStackTrace());
        }
        if (fileContent == null) {
            return false;
        }
        String tmpResult = new String(fileContent);
        parseDataFromXml(tmpResult);
        return true;
    }

    private class FilterItem {
        final String mChannelId;
        final int mImportance;
        final String mNotificationId;
        final String mPackageName;

        FilterItem(String packageName, String notificationId, String channelId, int importance) {
            this.mChannelId = channelId;
            this.mPackageName = packageName;
            this.mNotificationId = notificationId;
            this.mImportance = importance;
        }
    }
}
