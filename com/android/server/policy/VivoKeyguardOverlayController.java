package com.android.server.policy;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.telecom.DefaultDialerManager;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.WindowManagerPolicy;
import com.vivo.services.security.server.VivoPermissionService;
import com.vivo.services.vboost.VBoostConstants;
import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoKeyguardOverlayController {
    static final String ACTION_KOC_UPDATE_KEYWORDS = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_KeyguardOverlayController";
    static final String ACTION_KOC_UPDATE_WHITELIST = "com.vivo.permissionmanger.ACTION_LOAD_DB";
    private static final boolean DBG;
    public static final boolean IS_ENG = Build.TYPE.equals("branddebug");
    public static final boolean IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String KEYWORD_DISABLEKOC = "disableKOC";
    private static final String KEYWORD_ENABLEKOC = "enableKOC";
    public static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final String KOC_FEATURE_ENABLE = "enable_koc_feature";
    private static final String PM_CURRENT_STATE = "currentstate";
    private static String PM_KOC_URI = null;
    private static final String PM_PKGNAME = "pkgname";
    private static final String PM_PKG_UID = "pkguid";
    private static final String PM_SET_BY_USER = "setbyuser";
    private static final String REASON_ALLOWED_IN_PERMISSIONLIST = "allowedInlist";
    private static final String REASON_DEFAULT = "notInAnyList";
    private static final String REASON_FORBID_IN_PERMISSIONLIST = "fobidInlist";
    private static final String REASON_IN_BLACKLIST = "forbidInBlacklist";
    private static final String REASON_KOC_DISABLED = "kocDisabled";
    private static final String TAG = "VivoKeyguardOverlayController";
    private static final String UCS_KOC_URI = "content://com.vivo.daemonservice.unifiedconfigprovider/configs";
    private static boolean sPermissionManagerExist;
    private ContentObserver mContentObserver;
    private Context mContext;
    private boolean mEnableBlackList;
    private Handler mHandler;
    private IntentFilter mIntentFilter;
    private int mPkgRule;
    private boolean mEnabled = true;
    private HashMap<String, Integer> mPkgWhitelist = new HashMap<>();
    private ArrayList<String> mKOCKeywords = new ArrayList<>();
    private ArrayList<String> mKOCForbidComponents = new ArrayList<>();
    private WindowManagerPolicy.WindowState mLastOverlayWindow = null;
    private boolean mNeedForbid = false;
    private Runnable readPMKOCRunnable = new Runnable() { // from class: com.android.server.policy.VivoKeyguardOverlayController.2
        @Override // java.lang.Runnable
        public void run() {
            if (VivoKeyguardOverlayController.DBG) {
                VSlog.d(VivoKeyguardOverlayController.TAG, "readPMKOCRunnable!");
            }
            VivoKeyguardOverlayController.this.getKOCInfoFromPM();
        }
    };
    private Runnable readUCSKOCRunnable = new Runnable() { // from class: com.android.server.policy.VivoKeyguardOverlayController.3
        @Override // java.lang.Runnable
        public void run() {
            if (VivoKeyguardOverlayController.DBG) {
                VSlog.d(VivoKeyguardOverlayController.TAG, "readUCSKOCRunnable!");
            }
            VivoKeyguardOverlayController.this.getKOCInfoFromUCS();
        }
    };
    BroadcastReceiver mKOCReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoKeyguardOverlayController.4
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.d(VivoKeyguardOverlayController.TAG, "DEBUG_KOC:PMDBListener onReceive intent=" + intent);
            if (VivoKeyguardOverlayController.ACTION_KOC_UPDATE_KEYWORDS.equals(intent.getAction())) {
                VivoKeyguardOverlayController.this.mHandler.removeCallbacks(VivoKeyguardOverlayController.this.readUCSKOCRunnable);
                VivoKeyguardOverlayController.this.mHandler.postDelayed(VivoKeyguardOverlayController.this.readUCSKOCRunnable, 500L);
                return;
            }
            if (VivoKeyguardOverlayController.ACTION_KOC_UPDATE_WHITELIST.equals(intent.getAction())) {
                VivoKeyguardOverlayController.this.startObserver();
                VivoKeyguardOverlayController.this.mHandler.removeCallbacks(VivoKeyguardOverlayController.this.readPMKOCRunnable);
                VivoKeyguardOverlayController.this.mHandler.removeCallbacks(VivoKeyguardOverlayController.this.readUCSKOCRunnable);
                VivoKeyguardOverlayController.this.mHandler.postDelayed(VivoKeyguardOverlayController.this.readPMKOCRunnable, 500L);
                VivoKeyguardOverlayController.this.mHandler.postDelayed(VivoKeyguardOverlayController.this.readUCSKOCRunnable, 500L);
                return;
            }
            if ("android.intent.action.USER_SWITCHED".equals(intent.getAction())) {
                VivoKeyguardOverlayController.this.stopObserver();
                VivoKeyguardOverlayController.this.mHandler.removeCallbacks(VivoKeyguardOverlayController.this.readPMKOCRunnable);
                VivoKeyguardOverlayController.this.mHandler.postDelayed(VivoKeyguardOverlayController.this.readPMKOCRunnable, 500L);
                VivoKeyguardOverlayController.this.startObserver();
            }
        }
    };

    static {
        DBG = IS_LOG_CTRL_OPEN || IS_ENG;
        PM_KOC_URI = "content://com.vivo.permissionmanager.provider.permission/control_locked_screen_action";
        sPermissionManagerExist = true;
    }

    private static boolean isPermissionManagerAppExisted(Context context) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = context.getPackageManager();
        ApplicationInfo applicationInfo = null;
        try {
            applicationInfo = packageManager.getApplicationInfo(VivoPermissionService.INTENT_PERMISSION_MANAGER, 0);
        } catch (Exception e) {
            VSlog.e(TAG, "com.vivo.permissionmanager apk is not exsisted !");
        }
        return applicationInfo != null;
    }

    public VivoKeyguardOverlayController(Context context) {
        this.mEnableBlackList = this.mEnabled;
        this.mPkgRule = 0;
        sPermissionManagerExist = isPermissionManagerAppExisted(context);
        if (!sPermissionManagerExist) {
            PM_KOC_URI = "content://com.iqoo.secure.provider.secureprovider/control_locked_screen_action";
        }
        this.mContext = context;
        this.mHandler = UnifiedConfigThread.getHandler();
        this.mContentObserver = new DBObserver(this.mHandler);
        this.mEnableBlackList = true;
        this.mPkgRule = 1;
        IntentFilter KOCFilter = new IntentFilter();
        KOCFilter.addAction(ACTION_KOC_UPDATE_KEYWORDS);
        KOCFilter.addAction(ACTION_KOC_UPDATE_WHITELIST);
        KOCFilter.addAction("android.intent.action.USER_SWITCHED");
        context.registerReceiver(this.mKOCReceiver, KOCFilter, 2);
        try {
            Settings.System.putInt(this.mContext.getContentResolver(), KOC_FEATURE_ENABLE, 1);
        } catch (Exception e) {
        }
    }

    boolean getKOCInfoFromPM() {
        boolean moveToNext;
        if (DBG) {
            VSlog.d(TAG, "getKOCInfoFromPM START");
        }
        HashMap<String, Integer> itemInfoMap = new HashMap<>();
        ContentResolver resolver = this.mContext.getContentResolver();
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(ContentProvider.maybeAddUserId(Uri.parse(PM_KOC_URI), ActivityManager.getCurrentUser()), new String[]{"_id", "pkgname", PM_CURRENT_STATE}, null, null, null);
                if (cursor != null) {
                    boolean moveToNext2 = cursor.moveToFirst();
                    if (moveToNext2) {
                        do {
                            String pkgName = cursor.getString(1);
                            int currentState = cursor.getInt(2);
                            itemInfoMap.put(pkgName, Integer.valueOf(currentState));
                            if (DBG) {
                                VSlog.d(TAG, "GET pkgName=" + pkgName + " currentState=" + currentState);
                            }
                            moveToNext = cursor.moveToNext();
                        } while (moveToNext);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (cursor != null) {
                }
            }
            if (DBG) {
                VSlog.d(TAG, "getKOCInfoFromPM END itemInfoMap=" + itemInfoMap);
            }
            this.mPkgWhitelist = itemInfoMap;
            return true;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    boolean getKOCInfoFromUCS() {
        return getKOCInfoFromUCS(UCS_KOC_URI, "KeyguardOverlayController", "1", "1.0", this.mKOCForbidComponents);
    }

    /* JADX WARN: Removed duplicated region for block: B:27:0x00b3 A[PHI: r10 r11
      0x00b3: PHI (r10v5 'cursor' android.database.Cursor) = (r10v4 'cursor' android.database.Cursor), (r10v6 'cursor' android.database.Cursor) binds: [B:36:0x00dc, B:26:0x00b1] A[DONT_GENERATE, DONT_INLINE]
      0x00b3: PHI (r11v3 'error' boolean) = (r11v1 'error' boolean), (r11v4 'error' boolean) binds: [B:36:0x00dc, B:26:0x00b1] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:42:0x00e5  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean getKOCInfoFromUCS(java.lang.String r14, java.lang.String r15, java.lang.String r16, java.lang.String r17, java.util.ArrayList<java.lang.String> r18) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 233
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.VivoKeyguardOverlayController.getKOCInfoFromUCS(java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.util.ArrayList):boolean");
    }

    private void parseAndAddContent(StringReader reader, ArrayList<String> dstList) {
        if (DBG) {
            VSlog.d(TAG, "parseAndAddContent start");
        }
        if (dstList == null) {
            dstList = new ArrayList<>();
        } else {
            dstList.clear();
        }
        BufferedReader bufferedReader = null;
        try {
            try {
                bufferedReader = new BufferedReader(reader);
                for (String line = bufferedReader.readLine(); line != null; line = bufferedReader.readLine()) {
                    String decreptedLine = line;
                    if (DBG) {
                        VSlog.d(TAG, "parseAndAddContent line=" + decreptedLine);
                    }
                    if (decreptedLine != null) {
                        if (KEYWORD_DISABLEKOC.equals(decreptedLine)) {
                            this.mEnabled = false;
                            Settings.System.putInt(this.mContext.getContentResolver(), KOC_FEATURE_ENABLE, 0);
                            if (DBG) {
                                VSlog.d(TAG, "disable KOC!");
                            }
                        } else if (KEYWORD_ENABLEKOC.equals(decreptedLine)) {
                            this.mEnabled = true;
                            Settings.System.putInt(this.mContext.getContentResolver(), KOC_FEATURE_ENABLE, 1);
                            if (DBG) {
                                VSlog.d(TAG, "enable KOC!");
                            }
                        } else if (!dstList.contains(decreptedLine)) {
                            dstList.add(decreptedLine);
                        }
                    }
                }
                bufferedReader.close();
            } finally {
                if (bufferedReader != null) {
                }
            }
        } catch (Exception e) {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                } catch (Exception e2) {
                }
            }
        }
        if (DBG) {
            VSlog.d(TAG, "parseAndAddContent end " + dstList);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bringupPMSerivce(Message msg) {
        Intent intent;
        if (sPermissionManagerExist) {
            intent = new Intent("com.vivo.permissionmanger.ACTION_CONTROLED_NOTIFY");
            intent.setPackage(VivoPermissionService.INTENT_PERMISSION_MANAGER);
        } else {
            intent = new Intent("com.vivo.permissionmanger.ACTION_CONTROLED_NOTIFY");
            intent.setPackage("com.iqoo.secure");
        }
        intent.putExtras(msg.getData());
        try {
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VSlog.d(TAG, "bringupPMSerivce FAILED!!!! msg=" + msg);
        }
    }

    void sendKOCInfo(String packageName, String componentName, boolean result, int callerUid, String reason) {
        Bundle bundle = new Bundle();
        bundle.putString(VBoostConstants.BUNDLE_KEY_PKG_NAME, packageName);
        bundle.putString("componentName", componentName);
        bundle.putString("interceptState", result ? "false" : "true");
        bundle.putString("interceptReason", reason);
        bundle.putLong("time", System.currentTimeMillis());
        bundle.putInt("calleruid", callerUid);
        if (DBG) {
            VSlog.d(TAG, "sendInterceptInfo: " + packageName + "(callerUid:" + callerUid + ") bring up " + componentName + " is allowed? " + result + " Reason=" + reason);
        }
        final Message msg = new Message();
        msg.setData(bundle);
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoKeyguardOverlayController.1
            @Override // java.lang.Runnable
            public void run() {
                if (VivoKeyguardOverlayController.DBG) {
                    VSlog.d(VivoKeyguardOverlayController.TAG, "bringupPMSerivce! msg=" + msg);
                }
                VivoKeyguardOverlayController.this.bringupPMSerivce(msg);
            }
        }, 50L);
    }

    void startObserver() {
        if (DBG) {
            VSlog.d(TAG, "startObserver");
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.registerContentObserver(Uri.parse(PM_KOC_URI), true, this.mContentObserver, -2);
    }

    void stopObserver() {
        if (DBG) {
            VSlog.d(TAG, "stopObserver");
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.unregisterContentObserver(this.mContentObserver);
    }

    public boolean allowOverlayKeyguard(String packageName) {
        Integer state;
        if (!this.mEnabled || this.mPkgWhitelist == null) {
            return true;
        }
        String dialer = DefaultDialerManager.getDefaultDialerApplication(this.mContext);
        return (dialer != null && dialer.equals(packageName)) || (state = this.mPkgWhitelist.get(packageName)) == null || state.intValue() == 0;
    }

    public boolean allowOverlayKeyguard(String packageName, String componentName, int callerUid) {
        String reason;
        boolean res;
        String reason2;
        boolean res2;
        if (DBG) {
            VSlog.d(TAG, "allowOverlayKeyguard  for packageName=" + packageName + " mPkgWhitelist=" + this.mPkgWhitelist + " mKOCForbidComponents=" + this.mKOCForbidComponents);
        }
        if (packageName == null || packageName.length() == 0) {
            return true;
        }
        if (!this.mEnabled) {
            if (DBG) {
                VSlog.d(TAG, "1res mEnabled =" + this.mEnabled);
            }
            reason2 = REASON_KOC_DISABLED;
            res2 = true;
        } else {
            if (this.mPkgWhitelist != null) {
                Integer state = this.mPkgWhitelist.get(packageName);
                if (DBG) {
                    VSlog.d(TAG, "state for " + packageName + " is " + state);
                }
                if (state == null) {
                    if (DBG) {
                        VSlog.d(TAG, "2res state =" + state);
                    }
                    reason = REASON_DEFAULT;
                    res = true;
                } else if (state.intValue() == 0) {
                    if (DBG) {
                        VSlog.d(TAG, "3res state =" + state);
                    }
                    reason = REASON_ALLOWED_IN_PERMISSIONLIST;
                    res = true;
                } else {
                    if (DBG) {
                        VSlog.d(TAG, "4res state =" + state);
                    }
                    reason = REASON_FORBID_IN_PERMISSIONLIST;
                    res = false;
                }
            } else {
                if (DBG) {
                    VSlog.d(TAG, "ERROR!!mPkgWhitelist NOT INITED");
                }
                reason = REASON_DEFAULT;
                res = true;
            }
            if (res && this.mKOCForbidComponents != null) {
                if (DBG) {
                    VSlog.d(TAG, "5res mKOCForbidComponents =" + this.mKOCForbidComponents);
                }
                reason2 = reason;
                for (int j = this.mKOCForbidComponents.size() - 1; j >= 0; j--) {
                    String temp = this.mKOCForbidComponents.get(j);
                    if (componentName.endsWith(temp) || componentName.equals(temp)) {
                        reason2 = REASON_IN_BLACKLIST;
                        res = false;
                    }
                }
                res2 = res;
            } else {
                reason2 = reason;
                res2 = res;
            }
        }
        sendKOCInfo(packageName, componentName, res2, callerUid, reason2);
        return res2;
    }

    class DBObserver extends ContentObserver {
        public DBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (VivoKeyguardOverlayController.DBG) {
                VSlog.d(VivoKeyguardOverlayController.TAG, "PMDBListener onChange uri=" + uri);
            }
            VivoKeyguardOverlayController.this.mHandler.removeCallbacks(VivoKeyguardOverlayController.this.readPMKOCRunnable);
            VivoKeyguardOverlayController.this.mHandler.postDelayed(VivoKeyguardOverlayController.this.readPMKOCRunnable, 500L);
        }
    }
}
