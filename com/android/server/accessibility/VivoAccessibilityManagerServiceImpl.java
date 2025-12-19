package com.android.server.accessibility;

import android.app.AppGlobals;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManagerInternal;
import android.content.res.Resources;
import android.os.Binder;
import android.os.FtBuild;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.LocalServices;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAccessibilityManagerServiceImpl implements IVivoAccessibilityManagerService {
    private static final String ACCESSIBILITY_REPOERT_DELAY_TIME_KEY = "accessibility_report_delay_time";
    private static final int ACCESSIBILITY_REPORT_DELAY_TIME = 30000;
    private static final String ACCESSIBILTY_REPORT_ACTION = "vivo.intent.action.report_accessibility_inject_event";
    private static final String BLACK_APP_NAMES = "accessibility_report_black_names";
    private static final boolean IS_VOS = FtBuild.getOsName().equalsIgnoreCase("vos");
    private static final int MAX_COUNT = 51;
    private static final String TAG = "VivoAccessibilityManagerServiceImpl";
    private static final String THIRD_SCREEN_READ_PACKAGE = "com.android.tback:com.dianming.phoneapp:com.nirenr.talkman:com.bjbyhd.voiceback:com.aaa.xzhd.xzreader.voiceback:com.aaa.xzhd.xzreader.voiceback.pad:com.google.android.marvin.talkback";
    private static final String THIRD_SCREEN_READ_SETTINGS_NAME = "third_srceen_read_packages";
    private AppOpsManager mAppOpsManager;
    private Context mContext;
    private int mDelayTime;
    private Handler mHandler;
    private VivoAccessibilityNotificationManagerImpl mVivoAccessibilityNotificationManager;
    private VivoAccessibilityVcodeReportImpl mVivoAccessibilityVcodeReportImpl;
    private LinkedList<JSONObject> mLinkedList = new LinkedList<>();
    private List<String> mBlackList = new ArrayList();
    private int mCurrentUserId = 0;
    private PackageManagerInternal mPackageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
    private IPackageManager mPackageManager = AppGlobals.getPackageManager();

    public VivoAccessibilityManagerServiceImpl(Context context, Handler handler) {
        this.mHandler = handler;
        this.mContext = context;
        this.mVivoAccessibilityNotificationManager = new VivoAccessibilityNotificationManagerImpl(context, handler);
        this.mVivoAccessibilityVcodeReportImpl = new VivoAccessibilityVcodeReportImpl(context, handler);
    }

    public void switchUser(int userId) throws Resources.NotFoundException {
        this.mCurrentUserId = userId;
        writeThirdScreenReadPackage(userId);
        getBlackList(userId);
        getReportDelayTime(userId);
        this.mVivoAccessibilityNotificationManager.switchUser(userId);
        this.mVivoAccessibilityVcodeReportImpl.switchUser(userId);
    }

    public void bootCompleted() throws Resources.NotFoundException {
        this.mVivoAccessibilityNotificationManager.bootCompleted();
        this.mVivoAccessibilityVcodeReportImpl.bootCompleted();
    }

    private void writeThirdScreenReadPackage(int userId) {
        Settings.Secure.putStringForUser(this.mContext.getContentResolver(), THIRD_SCREEN_READ_SETTINGS_NAME, THIRD_SCREEN_READ_PACKAGE, userId);
    }

    public void performSystemAction(int actionId, String pkg) {
        synchronized (this.mLinkedList) {
            if (this.mBlackList.size() != 0 && this.mBlackList.contains(pkg)) {
                JSONObject jsonObject = makeJSONObject(actionId, pkg);
                if (jsonObject == null) {
                    return;
                }
                this.mLinkedList.add(jsonObject);
                int size = this.mLinkedList.size();
                if (size == 1) {
                    startReportRunnable();
                } else if (size == 51) {
                    this.mLinkedList.removeLast();
                }
            }
        }
    }

    private JSONObject makeJSONObject(int actionId, String pkg) throws JSONException {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("pk", pkg);
            jsonObject.put("at", "" + actionId);
            jsonObject.put("ts", "" + System.currentTimeMillis());
            return jsonObject;
        } catch (Exception e) {
            return null;
        }
    }

    private JSONArray makeJSONArray() {
        JSONArray jsonArray = new JSONArray();
        synchronized (this.mLinkedList) {
            for (int i = 0; i < this.mLinkedList.size(); i++) {
                jsonArray.put(this.mLinkedList.get(i));
            }
            this.mLinkedList.clear();
        }
        return jsonArray;
    }

    public void setBlackAppsList(List<String> blackList, String pkg) {
        if (!hasPermission(pkg)) {
            VSlog.w(TAG, pkg + "do not hasPermission setBlackAppsList");
            return;
        }
        synchronized (this.mLinkedList) {
            this.mBlackList.clear();
            if (blackList != null) {
                for (int i = 0; i < blackList.size(); i++) {
                    String blackApp = blackList.get(i);
                    if (!TextUtils.isEmpty(blackApp)) {
                        this.mBlackList.add(blackApp);
                    }
                }
            }
            setBlackListSettings();
        }
    }

    private void startReportRunnable() {
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.accessibility.VivoAccessibilityManagerServiceImpl.1
            @Override // java.lang.Runnable
            public void run() {
                VivoAccessibilityManagerServiceImpl.this.sendReportBroadcast();
            }
        }, this.mDelayTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendReportBroadcast() {
        Intent intent = new Intent(ACCESSIBILTY_REPORT_ACTION);
        JSONArray jsonArray = makeJSONArray();
        String reportString = jsonArray.toString();
        intent.putExtra("report_action", "" + reportString);
        intent.setPackage(IS_VOS ? "com.vivo.imanager" : "com.iqoo.secure");
        intent.addFlags(822083616);
        this.mContext.sendBroadcast(intent, "com.vivo.push.permission.performSystemAction");
    }

    private void getBlackList(int userId) {
        String blackString = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), BLACK_APP_NAMES, userId);
        if (!TextUtils.isEmpty(blackString)) {
            synchronized (this.mLinkedList) {
                this.mBlackList.clear();
                String[] apps = blackString.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                for (String appName : apps) {
                    if (!TextUtils.isEmpty(appName)) {
                        this.mBlackList.add(appName);
                    }
                }
            }
        }
    }

    private void setBlackListSettings() {
        int size = this.mBlackList.size();
        final StringBuilder stringBuilder = new StringBuilder();
        for (int i = 0; i < size; i++) {
            if (stringBuilder.length() > 0) {
                stringBuilder.append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            }
            stringBuilder.append(this.mBlackList.get(i));
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.accessibility.VivoAccessibilityManagerServiceImpl.2
            @Override // java.lang.Runnable
            public void run() {
                Settings.Secure.putStringForUser(VivoAccessibilityManagerServiceImpl.this.mContext.getContentResolver(), VivoAccessibilityManagerServiceImpl.BLACK_APP_NAMES, stringBuilder.toString(), VivoAccessibilityManagerServiceImpl.this.mCurrentUserId);
            }
        });
    }

    public void setReportTime(final int delaytime, String pkg) {
        if (!hasPermission(pkg)) {
            VSlog.w(TAG, pkg + "do not hasPermission setReportTime");
        } else if (delaytime > ACCESSIBILITY_REPORT_DELAY_TIME) {
            this.mDelayTime = delaytime;
            this.mHandler.post(new Runnable() { // from class: com.android.server.accessibility.VivoAccessibilityManagerServiceImpl.3
                @Override // java.lang.Runnable
                public void run() {
                    Settings.Secure.putIntForUser(VivoAccessibilityManagerServiceImpl.this.mContext.getContentResolver(), VivoAccessibilityManagerServiceImpl.ACCESSIBILITY_REPOERT_DELAY_TIME_KEY, delaytime, VivoAccessibilityManagerServiceImpl.this.mCurrentUserId);
                }
            });
        }
    }

    public void getReportDelayTime(int userId) {
        int time = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), ACCESSIBILITY_REPOERT_DELAY_TIME_KEY, 0, userId);
        this.mDelayTime = Math.max(ACCESSIBILITY_REPORT_DELAY_TIME, time);
    }

    public boolean hasPermission(String pkg) {
        int uid = Binder.getCallingUid();
        int userId = UserHandle.getUserId(uid);
        if (this.mPackageManagerInternal.isSameApp(pkg, uid, userId)) {
            try {
                ApplicationInfo appInfo = this.mPackageManagerInternal.getApplicationInfo(pkg, 0L, uid, userId);
                return isSystemApp(appInfo);
            } catch (Exception e) {
                VSlog.e(TAG, "hasPermission getApplicationInfo exception: " + e);
                return false;
            }
        }
        return false;
    }

    private boolean isSystemApp(ApplicationInfo appInfo) {
        return (appInfo == null || ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0)) ? false : true;
    }

    public boolean isPreUUpgrade() {
        if (this.mAppOpsManager == null) {
            this.mAppOpsManager = (AppOpsManager) this.mContext.getSystemService("appops");
        }
        try {
            boolean isPreUUpdate = this.mPackageManager.isPreUUpgrade();
            if (isPreUUpdate) {
                if (!this.mAppOpsManager.isECMStatusReady()) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            VSlog.e(TAG, "isPreUUpgrade error" + e.toString());
            return false;
        }
    }
}
