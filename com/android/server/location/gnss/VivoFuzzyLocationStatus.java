package com.android.server.location.gnss;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

/* loaded from: classes.dex */
public class VivoFuzzyLocationStatus {
    private static final int CUR_MODEL = 100;
    private static final Uri FUZZY_LOC_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/fuzzy_location_apps");
    private static final String TAG = "VivoFuzzyLocationStatus";
    private static VivoFuzzyLocationStatus vivoFuzzyLocationStatus;
    private ContentResolver contentResolver;
    private Handler handler;
    private VivoFuzzyLocationManager vivoFuzzyLocationManager;
    private Context context = null;
    private HashMap<Integer, ArrayList<String>> fuzzyAppsMap = new HashMap<>();
    private ArrayList<FuzzyAppsListener> fuzzyAppsListenerList = new ArrayList<>();
    private ConcurrentHashMap<Integer, HashMap<String, Integer>> fuzzyLocationApps = new ConcurrentHashMap<>();
    private ConcurrentHashMap<Integer, Integer> fuzzyUids = new ConcurrentHashMap<>();
    private boolean hasInitMap = false;
    private ContentObserver contentObserver = new ContentObserver(new Handler()) { // from class: com.android.server.location.gnss.VivoFuzzyLocationStatus.1
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange, uri);
            VivoFuzzyLocationStatus.this.handler.post(VivoFuzzyLocationStatus.this.updateFuzzyContent);
            VLog.d(VivoFuzzyLocationStatus.TAG, "FLM Fuzzy loc state changed");
        }
    };
    private Runnable updateFuzzyContent = new Runnable() { // from class: com.android.server.location.gnss.VivoFuzzyLocationStatus.2
        @Override // java.lang.Runnable
        public void run() throws Throwable {
            VivoFuzzyLocationStatus.this.updateFuzzyMaps();
            VivoFuzzyLocationStatus.this.hasInitMap = true;
        }
    };
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.gnss.VivoFuzzyLocationStatus.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VLog.d(VivoFuzzyLocationStatus.TAG, "receive broadcast intent, action: " + action);
            if (action != null && action.equals("android.intent.action.BOOT_COMPLETED")) {
                VivoFuzzyLocationStatus.this.handler.postDelayed(VivoFuzzyLocationStatus.this.updateFuzzyContent, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                VivoFuzzyLocationStatus.this.registerContentObserver();
            }
        }
    };

    protected interface FuzzyAppsListener {
        void onSettingsChanged(HashMap<Integer, ArrayList<String>> map);
    }

    public static synchronized VivoFuzzyLocationStatus getInstance() {
        if (vivoFuzzyLocationStatus == null) {
            vivoFuzzyLocationStatus = new VivoFuzzyLocationStatus();
        }
        return vivoFuzzyLocationStatus;
    }

    public void init(Context context, Handler handler) {
        this.context = context;
        this.contentResolver = context.getContentResolver();
        this.handler = handler;
        this.vivoFuzzyLocationManager = VivoFuzzyLocationManager.getInstance(null);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        context.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, handler, 2);
    }

    public void registerFuzzyAppListener(FuzzyAppsListener fuzzyAppsListener) {
        if (fuzzyAppsListener != null) {
            this.fuzzyAppsListenerList.add(fuzzyAppsListener);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerContentObserver() {
        if (this.contentResolver != null) {
            VLog.d(TAG, "FLM registerContentObserver");
            try {
                this.contentResolver.registerContentObserver(FUZZY_LOC_URI, true, this.contentObserver, -1);
            } catch (Exception e) {
                VLog.e(TAG, "FLM registerContentObserver failed: " + e.toString());
            }
        }
    }

    public boolean getFuzzyLocStatus(String packageName) {
        int userId = UserHandle.getCallingUserId();
        HashMap<String, Integer> map = this.fuzzyLocationApps.get(Integer.valueOf(userId));
        boolean isFuzzy = false;
        if (map == null && this.contentResolver != null) {
            VLog.d(TAG, "fuzzy map is null, updated " + this.hasInitMap);
            if (!this.hasInitMap) {
                this.handler.post(this.updateFuzzyContent);
            }
        }
        if (map != null && map.containsKey(packageName)) {
            isFuzzy = map.get(packageName).intValue() == 1;
        }
        VLog.d(TAG, "fuzzy query " + packageName + " got " + isFuzzy);
        return isFuzzy;
    }

    public boolean getFuzzyLocStatus(int uid) {
        if (this.vivoFuzzyLocationManager != null && !this.vivoFuzzyLocationManager.isSupportFuzzyClone()) {
            return getFuzzyLocStatus(this.vivoFuzzyLocationManager.getUidPackageName(uid));
        }
        HashMap<Integer, Integer> map = new HashMap<>(this.fuzzyUids);
        boolean isFuzzy = false;
        if (map.isEmpty() && this.contentResolver != null) {
            VLog.d(TAG, "fuzzy map is null, updated " + this.hasInitMap);
            if (!this.hasInitMap) {
                this.handler.post(this.updateFuzzyContent);
            }
        }
        if (!map.isEmpty() && map.containsKey(Integer.valueOf(uid))) {
            isFuzzy = map.get(Integer.valueOf(uid)).intValue() == 1;
        }
        VLog.d(TAG, "fuzzy query " + uid + " got " + isFuzzy);
        return isFuzzy;
    }

    public boolean isFuzzyUidEmpty() {
        if (this.fuzzyUids == null) {
            return true;
        }
        return this.fuzzyUids.isEmpty();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:108:0x02c4  */
    /* JADX WARN: Removed duplicated region for block: B:135:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateFuzzyMaps() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 719
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.gnss.VivoFuzzyLocationStatus.updateFuzzyMaps():void");
    }
}
