package com.android.server.notification;

import android.app.ActivityManagerInternal;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Xml;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.aiengine.sdk.fw.AieAbilityManager;
import com.vivo.aiengine.sdk.fw.IAbilityCallback;
import com.vivo.aiengine.sdk.fw.IConnectionListener;
import com.vivo.aiengine.sdk.fw.bean.Request;
import com.vivo.aiengine.sdk.fw.bean.Response;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import vivo.util.AESUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NotificationClassifyManager {
    private static final String AIE = "AIEngine";
    private static final String ALLOW = "allow";
    private static final boolean ALLOW_OVERSEAS = false;
    private static final String ATTR_SPLIT = "--";
    private static final String CLASSIFY = "NotificationClassify";
    private static final String CONFIG_XML_PATH = "/data/bbkcore/notification_classify_config.xml";
    private static final boolean DEFAULT_ALLOW = true;
    private static final int DEFAULT_IMPORTANCE = -1;
    private static final int DEFAULT_IMPORTANCE_FOR_LUCKY_MONEY = 3;
    private static final int DEFAULT_IMPORTANCE_FOR_PROCESSBAR = -1;
    public static final int IMPORTANCE_DEFAULT = -1;
    public static final int IMPORTANCE_HIGH = 3;
    public static final int IMPORTANCE_INVALID = Integer.MIN_VALUE;
    public static final int IMPORTANCE_NON = 1;
    public static final int IMPORTANCE_NORMAL = 2;
    private static final int INTERNAL_NOTIFICATION_TYPE_PUSH = 1;
    private static final String ISROM14 = "isrom14";
    private static final String KEY_WECHAT_LUCKY_MONEY = "MainUI_User_Last_Msg_Type";
    private static final int MAX_CACHE_INTERNAL_TIME = 10000;
    private static final int MSG_TYPE_WECHAT_LUCKY_MONEY = 436207665;
    private static final String NAME = "name";
    private static final String PKG = "package";
    private static final String REGEX = ".*[\\|]-?[1-9]\\d*$";
    private static final String SEPARATOR = "|";
    private static final String SEPARATOR_SPLIT = "\\|";
    private static final String TAG = "NotificationClassifyManager";
    private static final String TYPE = "notificationClassify";
    private static final String UID = "uid";
    private static final String USEROM14 = "userom14";
    private static final String WECHAT_PACKAGE_NAME = "com.tencent.mm";
    private static final long intervalTime = 600000;
    private static final String key_app_name = "app_name";
    private static final String key_classifies = "classifies";
    private static final String key_classifies_confidence = "confidence";
    private static final String key_classifies_label = "label";
    private static final String key_clearable = "clearable";
    private static final String key_content = "content";
    private static final String key_data = "data";
    private static final String key_error = "errorCode";
    private static final String key_id = "id";
    private static final String key_intent = "intent";
    private static final String key_intent_action = "action";
    private static final String key_intent_categories = "categories";
    private static final String key_intent_component = "component";
    private static final String key_intent_component_className = "className";
    private static final String key_intent_component_packageName = "packageName";
    private static final String key_intent_intentUri = "intentUri";
    private static final String key_isForeground = "isForeground";
    private static final String key_model = "model";
    private static final String key_ongoing = "ongoing";
    private static final String key_package_name = "package_name";
    private static final String key_request_id = "requestId";
    private static final String key_text = "text";
    private static final String key_title = "title";
    private static final String key_type = "type";
    private static final String key_ver = "ver";
    private static final String key_when = "when";
    private static final String serviceAction = "com.vivo.aiengine.intent.action.NLP_SERVICE";
    private static final String servicePkg = "com.vivo.aiengine";
    private static final int version = 1;
    private Handler aieHandler;
    Context context;
    private IAbilityCallback mAbilityCallback;
    AieAbilityManager mAbilityManager;
    private final IConnectionListener mConnectionListener;
    Handler mHandler;
    private HandlerThread mHandlerThread;
    private final NotificationIntelligentFilterManager mNotificationIntelligentFilterManager;
    NotificationManagerService mNotificationManagerService;
    private boolean mOriginOsOver14;
    private float mRomVersion;
    Runnable overrideXmlRunnalbe;
    PackageManager packageManager;
    private static String aieCode = "108535799254915000";
    private static String abilityId = "1001-8888-FF0010";
    private static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final long RESTRICTION_INTERVAL = SystemProperties.getLong("persist.sys.notification_classify_interval", 10000);
    private static final int MAX_INVOKE_SERVICE_COUNT = SystemProperties.getInt("persist.sys.notification_classify_max_invoke", 30);
    private static final long SUSPEND_INVOKE_MILLISECONDS = SystemProperties.getLong("persist.sys.notification_classify_suspend", 60000);
    private static final String[] LOCAL_WHITE_LIST = {"com.tencent.mm", "com.tencent.mobileqq"};
    final Object mNotificationClassifyLock = new Object();
    private ArrayMap<String, NotificationClassifiedInternal> mEnqueuedNotificationList = new ArrayMap<>();
    private ArrayMap<String, NotificationClassifiedInternal> mDelayedNotificationList = new ArrayMap<>();
    private boolean mAllow = true;
    private ArrayList<String> mNotDefaultAllowPackagesList = new ArrayList<>();
    private ArrayMap<String, RestrictionRule> mRestrictionRules = new ArrayMap<>();
    private ArrayList<String> mAllowedPackageList = new ArrayList<>();
    private int mCurrentUserId = UserHandle.myUserId();
    private final ArrayMap<Integer, Boolean> mMultiUserAllowState = new ArrayMap<>(10);
    private ArrayMap<String, Boolean> mPackageNeedClassifyState = new ArrayMap<>();

    /* renamed from: com.android.server.notification.NotificationClassifyManager$2, reason: invalid class name */
    class AnonymousClass2 implements IConnectionListener {
        AnonymousClass2() {
        }

        public void onConnected() {
            VSlog.d(NotificationClassifyManager.TAG, "connected succeed");
        }

        public void onDisconnected(int code, String msg) {
            VSlog.d(NotificationClassifyManager.TAG, "disconnected , code=" + code + ", msg=" + msg);
            NotificationClassifyManager.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.NotificationClassifyManager$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onDisconnected$0();
                }
            }, 1000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDisconnected$0() {
            if (NotificationClassifyManager.this.mAbilityManager != null && !NotificationClassifyManager.this.mAbilityManager.isConnected()) {
                NotificationClassifyManager.this.mAbilityManager.tryConnect();
            }
        }
    }

    public NotificationClassifyManager(PackageManager packageManager, Context context, Handler mHandler, NotificationManagerService notificationManagerService, HandlerThread handlerThread) {
        this.mOriginOsOver14 = Float.valueOf(FtBuild.getFirstOsVersion()).floatValue() >= 14.0f;
        this.mRomVersion = FtBuild.getRomVersion();
        this.mAbilityManager = null;
        this.aieHandler = null;
        this.mAbilityCallback = new IAbilityCallback() { // from class: com.android.server.notification.NotificationClassifyManager.1
            public void onResult(Response response) {
                JSONObject data = null;
                if (response != null) {
                    try {
                        int code = response.getRespCode();
                        if (code == 200) {
                            data = response.getResult();
                        }
                        if (data == null) {
                            return;
                        }
                        VSlog.d(NotificationClassifyManager.TAG, "onCallback response=" + response.toString());
                        synchronized (NotificationClassifyManager.this.mNotificationClassifyLock) {
                            String key = data.getString(NotificationClassifyManager.key_request_id);
                            int index = NotificationClassifyManager.this.mEnqueuedNotificationList.indexOfKey(key);
                            boolean isExist = false;
                            if (index >= 0) {
                                VSlog.d(NotificationClassifyManager.TAG, "notification classified succeeded.");
                                NotificationClassifiedInternal internalRecord = (NotificationClassifiedInternal) NotificationClassifyManager.this.mEnqueuedNotificationList.get(key);
                                if (internalRecord != null) {
                                    isExist = true;
                                }
                                if (isExist) {
                                    NotificationClassifyManager.this.parseResponse2Record(data, internalRecord);
                                    RestrictionRule rule = null;
                                    String pkg = internalRecord.getPkg();
                                    if (NotificationClassifyManager.this.mRestrictionRules.containsKey(pkg)) {
                                        rule = (RestrictionRule) NotificationClassifyManager.this.mRestrictionRules.get(pkg);
                                    }
                                    if (rule == null) {
                                        rule = NotificationClassifyManager.this.new RestrictionRule();
                                    }
                                    NotificationClassifyManager.this.mRestrictionRules.put(pkg, rule);
                                    rule.setLastClassifyResultOfPkg(internalRecord.getImportance());
                                }
                                return;
                            }
                            VSlog.d(NotificationClassifyManager.TAG, "notification classified failed.The value of serial returned by the server is not found. requestId=" + key);
                        }
                    } catch (JSONException e) {
                        VSlog.e(NotificationClassifyManager.TAG, "AIECallback failed.");
                    }
                }
            }
        };
        this.mConnectionListener = new AnonymousClass2();
        this.overrideXmlRunnalbe = new Runnable() { // from class: com.android.server.notification.NotificationClassifyManager.3
            @Override // java.lang.Runnable
            public void run() {
                String str;
                String str2;
                synchronized (NotificationClassifyManager.this.mNotificationClassifyLock) {
                    VSlog.v(NotificationClassifyManager.TAG, "save notification classify config.");
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    NotificationClassifyManager.this.writeXml(baos, NotificationClassifyManager.this.mNotDefaultAllowPackagesList, NotificationClassifyManager.this.mAllowedPackageList);
                    File dstFile = new File(NotificationClassifyManager.CONFIG_XML_PATH);
                    if (dstFile.exists() && dstFile.isFile()) {
                        dstFile.delete();
                    }
                    FileWriter fileWriter = null;
                    BufferedWriter bufferedWriter = null;
                    try {
                        try {
                            dstFile.createNewFile();
                            fileWriter = new FileWriter(dstFile);
                            bufferedWriter = new BufferedWriter(fileWriter);
                            String content = baos.toString();
                            bufferedWriter.write(AESUtils.aesEncryptForP(content));
                            try {
                                bufferedWriter.close();
                                fileWriter.close();
                                baos.close();
                            } catch (Exception ex) {
                                str = NotificationClassifyManager.TAG;
                                str2 = "overrideXmlRunnalbe close resource cause exception: " + ex.fillInStackTrace();
                                VSlog.d(str, str2);
                            }
                        } catch (Exception e) {
                            VSlog.d(NotificationClassifyManager.TAG, "overrideXmlRunnalbe cause exception: " + e.fillInStackTrace());
                            if (bufferedWriter != null) {
                                try {
                                    bufferedWriter.close();
                                } catch (Exception ex2) {
                                    str = NotificationClassifyManager.TAG;
                                    str2 = "overrideXmlRunnalbe close resource cause exception: " + ex2.fillInStackTrace();
                                    VSlog.d(str, str2);
                                }
                            }
                            if (fileWriter != null) {
                                fileWriter.close();
                            }
                            baos.close();
                        }
                    } finally {
                        if (bufferedWriter != null) {
                            try {
                            } catch (Exception ex3) {
                            }
                        }
                    }
                }
            }
        };
        this.packageManager = packageManager;
        this.context = context;
        this.mHandler = mHandler;
        this.mNotificationManagerService = notificationManagerService;
        this.mNotificationIntelligentFilterManager = new NotificationIntelligentFilterManager(context);
        this.mHandlerThread = handlerThread;
        handleThirdAppState();
    }

    public void onStart() {
        if (IS_OVERSEAS) {
            return;
        }
        ActivityManagerInternal activityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        if (activityManagerInternal != null) {
            this.mCurrentUserId = activityManagerInternal.getCurrentUserId();
        }
        this.mNotificationIntelligentFilterManager.onStart();
        init();
        Looper looper = this.mHandlerThread.getLooper();
        this.aieHandler = new Handler(looper);
        this.mAbilityManager = AieAbilityManager.create(aieCode);
        this.mAbilityManager.init(this.context, this.aieHandler);
        this.mAbilityManager.addConnectionListener(this.mConnectionListener);
        this.aieHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.NotificationClassifyManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onStart$0();
            }
        }, 3000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStart$0() {
        this.mAbilityManager.tryConnect();
    }

    public void enqueueClassified(StatusBarNotification statusBarNotification) {
        if (IS_OVERSEAS) {
            return;
        }
        if (statusBarNotification == null || (statusBarNotification != null && statusBarNotification.getNotification().isCustomNotification().booleanValue())) {
            VSlog.d(TAG, "notification is null or custom.");
            return;
        }
        synchronized (this.mNotificationClassifyLock) {
            NotificationChannel channel = this.mNotificationManagerService.getInternalService().getNotificationChannel(statusBarNotification.getPackageName(), statusBarNotification.getUid(), statusBarNotification.getNotification().getChannelId());
            if (areVivoCustomNotificationEnabledForPackage(statusBarNotification.getPackageName(), statusBarNotification.getUid()) && channel != null && channel.isAcceptNotificationClassifyManage()) {
                NotificationClassifiedInternal internalRecord = new NotificationClassifiedInternal();
                String key = statusBarNotification.getKey();
                internalRecord.setKeyOfNotification(key);
                internalRecord.setNotificationPostTime(statusBarNotification.getPostTime());
                final Request mRequest = new Request(abilityId);
                String pkg = statusBarNotification.getPackageName();
                internalRecord.setPkg(pkg);
                if (preClassify(statusBarNotification, internalRecord)) {
                    this.mEnqueuedNotificationList.put(key, internalRecord);
                    VSlog.d(TAG, "preproccess notification.");
                    return;
                }
                JSONObject jsonNotification = toJsonFormat(statusBarNotification);
                if (jsonNotification == null) {
                    VSlog.d(TAG, "json notification is null or empty. key=" + statusBarNotification.getKey());
                    return;
                }
                RestrictionRule rule = null;
                if (this.mRestrictionRules.containsKey(pkg)) {
                    rule = this.mRestrictionRules.get(pkg);
                }
                if (rule == null) {
                    rule = new RestrictionRule();
                }
                this.mRestrictionRules.put(pkg, rule);
                if (rule.isNeedSuspend()) {
                    this.mEnqueuedNotificationList.put(key, internalRecord);
                    internalRecord.setImportance(rule.getLastClassifyResultOfPkg());
                    VSlog.d(TAG, "not allow to classify by restriction rule. pkg=" + pkg + rule.toString());
                    return;
                } else {
                    rule.registerInvokeService();
                    VSlog.d(TAG, "send to service. key=" + key);
                    this.mEnqueuedNotificationList.put(key, internalRecord);
                    mRequest.setParams(jsonNotification);
                    this.aieHandler.post(new Runnable() { // from class: com.android.server.notification.NotificationClassifyManager$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$enqueueClassified$1(mRequest);
                        }
                    });
                    return;
                }
            }
            VSlog.d(TAG, "pkg=" + statusBarNotification.getPackageName() + " is not allow to classify.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enqueueClassified$1(Request mRequest) {
        VSlog.d(TAG, "Another thread queryAsync " + System.currentTimeMillis());
        this.mAbilityManager.tryConnect();
        this.mAbilityManager.queryAsync(mRequest, this.mAbilityCallback);
    }

    private void resolveDelayedClassifyRequest() {
        synchronized (this.mNotificationClassifyLock) {
            if (this.mDelayedNotificationList != null && !this.mDelayedNotificationList.isEmpty()) {
                for (NotificationClassifiedInternal record : this.mDelayedNotificationList.values()) {
                    final Request mRequest = new Request(abilityId);
                    mRequest.setParams(record.getJsonNotification());
                    this.mEnqueuedNotificationList.put(record.getKeyOfNotification(), record);
                    this.aieHandler.post(new Runnable() { // from class: com.android.server.notification.NotificationClassifyManager$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$resolveDelayedClassifyRequest$2(mRequest);
                        }
                    });
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resolveDelayedClassifyRequest$2(Request mRequest) {
        this.mAbilityManager.tryConnect();
        this.mAbilityManager.queryAsync(mRequest, this.mAbilityCallback);
    }

    public int getNotificationClassifiedResult(String key, long postTime) {
        if (IS_OVERSEAS) {
            return -1;
        }
        int importance = -1;
        synchronized (this.mNotificationClassifyLock) {
            NotificationClassifiedInternal record = findNotificationClassifiedResult(key, postTime);
            if (record != null) {
                importance = record.getImportance();
                String serial = record.getSerial();
                if (this.mEnqueuedNotificationList.containsKey(record.getKeyOfNotification())) {
                    this.mEnqueuedNotificationList.remove(record.getKeyOfNotification());
                }
                if (this.mDelayedNotificationList.containsKey(record.getKeyOfNotification())) {
                    this.mDelayedNotificationList.remove(record.getKeyOfNotification());
                }
                VSlog.d(TAG, "get notification classified result.  " + key + " postTime=" + postTime + " serial=" + serial);
            } else {
                VSlog.d(TAG, "get notification classified result: result not found. key=" + key + " postTime=" + postTime);
            }
        }
        if (NotificationManagerService.DBG) {
            VSlog.v(TAG, "getNotificationClassifiedResult key=" + key + " postTime=" + postTime + " classifiedImportance=" + importance);
        }
        return importance;
    }

    public void removeNotificationClassifiedResult(String key, long postTime) {
        if (IS_OVERSEAS) {
            return;
        }
        synchronized (this.mNotificationClassifyLock) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "remove notification classified result by key." + key);
            }
            removeClassifiedResultsByKey(key, this.mEnqueuedNotificationList);
            removeClassifiedResultsByKey(key, this.mDelayedNotificationList);
        }
    }

    private void removeClassifiedResultsByKey(String key, ArrayMap<String, NotificationClassifiedInternal> srcList) {
        if (key == null) {
            return;
        }
        Iterator<Map.Entry<String, NotificationClassifiedInternal>> it = srcList.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, NotificationClassifiedInternal> entry = it.next();
            NotificationClassifiedInternal tmp = entry.getValue();
            if (key.equals(tmp.keyOfNotification)) {
                if (NotificationManagerService.DBG) {
                    VSlog.v(TAG, "remove result by key." + tmp.keyOfNotification + " postTime=" + tmp.notificationPostTime + " serial=" + tmp.getSerial());
                }
                it.remove();
            }
        }
    }

    public boolean areVivoCustomNotificationEnabled() {
        if (IS_OVERSEAS) {
            return true;
        }
        return this.mAllow;
    }

    private boolean isPackageEnabled(String key) {
        boolean result;
        synchronized (this.mNotificationClassifyLock) {
            if (this.mOriginOsOver14) {
                result = false;
                if (this.mAllowedPackageList.contains(key)) {
                    result = true;
                }
            } else {
                result = true;
                if (this.mNotDefaultAllowPackagesList.contains(key)) {
                    result = false;
                }
            }
        }
        return result;
    }

    public void listenAppInstall(Intent intent) {
        String key;
        synchronized (this.mNotificationClassifyLock) {
            int uid = -1;
            if (IS_OVERSEAS) {
                return;
            }
            Uri uri = intent.getData();
            if (uri == null) {
                return;
            }
            String pkgName = uri.getSchemeSpecificPart();
            if (pkgName == null) {
                return;
            }
            if (intent.getIntExtra("android.intent.extra.UID", -1) != -1) {
                uid = intent.getIntExtra("android.intent.extra.UID", -1);
                key = toKey(pkgName, uid);
            } else {
                try {
                    PackageInfo info = this.packageManager.getPackageInfoAsUser(pkgName, 0, this.mCurrentUserId);
                    key = toKey(pkgName, info.applicationInfo.uid);
                } catch (PackageManager.NameNotFoundException e) {
                    return;
                }
            }
            if (isAppNeedHandle(uid, pkgName)) {
                this.mPackageNeedClassifyState.put(key, Boolean.valueOf(this.mOriginOsOver14 ? false : true));
            }
        }
    }

    private void mayBeRemoveAIE() {
        synchronized (this.mNotificationClassifyLock) {
            if (!this.mPackageNeedClassifyState.isEmpty()) {
                boolean z = true;
                if (this.mPackageNeedClassifyState.containsValue(true)) {
                    z = false;
                }
                setAieState(z);
            }
        }
    }

    private void setAieState(boolean result) {
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                Settings.Global.putInt(this.context.getContentResolver(), "AIE_STATE", result ? 1 : 0);
            } catch (Exception e) {
                VSlog.d(TAG, "setAieState error");
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private void handleThirdAppState() {
        synchronized (this.mNotificationClassifyLock) {
            this.mPackageNeedClassifyState.clear();
            PackageManager packageManager = this.context.getPackageManager();
            List<PackageInfo> packageList = packageManager.getInstalledPackages(this.mCurrentUserId);
            for (PackageInfo packageInfo : packageList) {
                if (packageInfo.packageName != null) {
                    if (isAppNeedHandle(packageInfo.applicationInfo.uid, packageInfo.packageName)) {
                        boolean thirdAppState = false;
                        String key = toKey(packageInfo.packageName, packageInfo.applicationInfo.uid);
                        if (this.mOriginOsOver14) {
                            if (this.mAllowedPackageList.contains(key)) {
                                thirdAppState = true;
                            }
                        } else if (!this.mNotDefaultAllowPackagesList.contains(key)) {
                            thirdAppState = true;
                        }
                        this.mPackageNeedClassifyState.put(key, Boolean.valueOf(thirdAppState));
                    }
                }
            }
            mayBeRemoveAIE();
        }
    }

    private boolean isAppNeedHandle(int uid, String pkgName) {
        return (this.packageManager.isSystemApp(uid) || this.mNotificationIntelligentFilterManager.isNotificationNoNeedClassify(pkgName)) ? false : true;
    }

    public boolean areVivoCustomNotificationEnabledForPackage(String pkg, int uid) {
        boolean zIsPackageEnabled;
        if (IS_OVERSEAS) {
            return true;
        }
        synchronized (this.mNotificationClassifyLock) {
            zIsPackageEnabled = isPackageEnabled(toKey(pkg, uid));
        }
        return zIsPackageEnabled;
    }

    public void setVivoCustomNotificationEnabled(boolean enabled) {
        if (IS_OVERSEAS) {
            return;
        }
        this.mAllow = enabled;
        overrideXml();
    }

    public void setVivoCustomNotificationEnabledForPackage(String pkg, int uid, boolean enabled) {
        if (IS_OVERSEAS) {
            return;
        }
        VSlog.d(TAG, "setCustomSwitch pkg " + pkg + " enabled " + enabled);
        synchronized (this.mNotificationClassifyLock) {
            try {
                this.packageManager.getPackageInfo(pkg, 0);
                String key = toKey(pkg, uid);
                if (true == enabled) {
                    this.mPackageNeedClassifyState.put(key, true);
                    if (this.mOriginOsOver14) {
                        if (!this.mAllowedPackageList.contains(key)) {
                            this.mAllowedPackageList.add(key);
                        }
                    } else {
                        this.mNotDefaultAllowPackagesList.remove(key);
                    }
                } else {
                    this.mPackageNeedClassifyState.put(key, false);
                    if (this.mOriginOsOver14) {
                        this.mAllowedPackageList.remove(key);
                    } else if (!this.mNotDefaultAllowPackagesList.contains(key)) {
                        this.mNotDefaultAllowPackagesList.add(key);
                    }
                }
                overrideXml();
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.d(TAG, "checkout " + pkg + " NameNotFoundException");
                return;
            }
        }
        if (!enabled) {
            mayBeRemoveAIE();
        } else {
            setAieState(false);
        }
    }

    public void checkWhenAppUnInstalled(Intent intent, int changeUserId) {
        Uri uri;
        String pkgName;
        if (IS_OVERSEAS || (uri = intent.getData()) == null || (pkgName = uri.getSchemeSpecificPart()) == null) {
            return;
        }
        try {
            PackageInfo info = this.packageManager.getPackageInfoAsUser(pkgName, 0, changeUserId);
            int uid = info.applicationInfo.uid;
            boolean isNeed2Write = false;
            synchronized (this.mNotificationClassifyLock) {
                String key = toKey(pkgName, uid);
                if (this.mAllowedPackageList.contains(key) || this.mNotDefaultAllowPackagesList.contains(key)) {
                    this.mAllowedPackageList.remove(key);
                    this.mNotDefaultAllowPackagesList.remove(key);
                    this.mPackageNeedClassifyState.remove(key);
                    isNeed2Write = true;
                }
                this.mRestrictionRules.remove(pkgName);
            }
            if (isNeed2Write) {
                overrideXml();
            }
        } catch (PackageManager.NameNotFoundException e) {
        }
    }

    private void overrideXml() {
        this.mHandler.removeCallbacks(this.overrideXmlRunnalbe);
        this.mHandler.postDelayed(this.overrideXmlRunnalbe, 3000L);
    }

    private void init() {
        synchronized (this.mNotificationClassifyLock) {
            File file = new File(CONFIG_XML_PATH);
            String result = readByBufferedReader(file);
            if (result != null) {
                String decryptedResult = AESUtils.aesDecryptForP(result);
                if (decryptedResult != null) {
                    readXml(new ByteArrayInputStream(decryptedResult.getBytes()), this.mNotDefaultAllowPackagesList, this.mAllowedPackageList);
                } else {
                    VSlog.d(TAG, "Decrypt config file failed.");
                }
            } else if (this.mRomVersion >= 14.0d) {
                this.mOriginOsOver14 = true;
            }
        }
    }

    private String readByBufferedReader(File file) throws IOException {
        if (file == null || !file.exists()) {
            return null;
        }
        BufferedReader bufferedReader = null;
        StringBuffer buffer = null;
        try {
            try {
                try {
                    bufferedReader = new BufferedReader(new FileReader(file));
                    while (true) {
                        String line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        buffer.append(line).append("\n");
                    }
                    bufferedReader.close();
                } catch (Throwable th) {
                    if (bufferedReader != null) {
                        try {
                            bufferedReader.close();
                        } catch (Exception e) {
                        }
                    }
                    throw th;
                }
            } catch (Exception e2) {
                VSlog.e(TAG, "Buffered Reader failed! " + e2.fillInStackTrace());
                if (bufferedReader != null) {
                    bufferedReader.close();
                }
            }
        } catch (Exception e3) {
        }
        if (buffer != null) {
            return buffer.toString();
        }
        return null;
    }

    private NotificationClassifiedInternal findNotificationClassifiedResult(String key, long postTime) {
        int size = this.mEnqueuedNotificationList.size();
        for (int i = 0; i < size; i++) {
            NotificationClassifiedInternal tmp = this.mEnqueuedNotificationList.valueAt(i);
            if (tmp != null && key != null && key.equals(tmp.getKeyOfNotification()) && tmp.getNotificationPostTime() == postTime) {
                return tmp;
            }
        }
        int size2 = this.mDelayedNotificationList.size();
        for (int i2 = 0; i2 < size2; i2++) {
            NotificationClassifiedInternal tmp2 = this.mDelayedNotificationList.valueAt(i2);
            if (tmp2 != null && key != null && key.equals(tmp2.getKeyOfNotification()) && tmp2.getNotificationPostTime() == postTime) {
                return tmp2;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseResponse2Record(JSONObject data, NotificationClassifiedInternal internalRecord) throws NumberFormatException {
        if (internalRecord == null) {
            return;
        }
        int importance = -1;
        try {
            importance = Integer.parseInt(data.getString(key_classifies_label));
        } catch (Exception e) {
            VSlog.e(TAG, "parse classify result error");
        }
        internalRecord.setImportance(importance);
    }

    private JSONObject toJsonFormat(StatusBarNotification n) {
        String appName;
        if (n == null) {
            return null;
        }
        ApplicationInfo applicationInfo = (ApplicationInfo) n.getNotification().extras.getParcelable("android.appInfo");
        if (applicationInfo != null) {
            appName = applicationInfo.loadLabel(this.packageManager) != null ? applicationInfo.loadLabel(this.packageManager).toString() : "";
        } else {
            try {
                int userId = n.getUserId();
                String pkg = n.getPackageName();
                appName = this.packageManager.getApplicationInfoAsUser(pkg, 128, userId == -1 ? 0 : userId).loadLabel(this.packageManager).toString();
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "pkg not found.", e);
                appName = "";
            }
        }
        return toJsonFormat(n.getPackageName(), appName, n.getId(), n.getNotification(), n.getKey());
    }

    private JSONObject toJsonFormat(String pkg, String appName, int id, Notification notification, String key) throws JSONException {
        CharSequence titleCharSequence;
        CharSequence textCharSequence;
        String intentUri;
        if (notification == null) {
            return null;
        }
        JSONObject jSONObject = new JSONObject();
        JSONObject jsonObject_Intent = new JSONObject();
        JSONArray jsonArray_Categories = new JSONArray();
        JSONObject jsonObject_Component = new JSONObject();
        Intent intent = notification.contentIntent != null ? notification.contentIntent.getIntent() : null;
        try {
            jSONObject.put(key_package_name, pkg);
            try {
                jSONObject.put("app_name", appName);
                Bundle extras = notification.extras;
                titleCharSequence = extras.getCharSequence("android.title");
                textCharSequence = extras.getCharSequence("android.text");
                try {
                } catch (JSONException e) {
                    e = e;
                }
            } catch (JSONException e2) {
                e = e2;
                VSlog.e(TAG, "Change notification to json failed.", e.fillInStackTrace());
                return jSONObject;
            }
        } catch (JSONException e3) {
            e = e3;
        }
        if (titleCharSequence == null && textCharSequence == null) {
            VSlog.d(TAG, "notification title and text is null.");
            return null;
        }
        String title = titleCharSequence == null ? "" : titleCharSequence.toString();
        String text = textCharSequence == null ? "" : textCharSequence.toString();
        String title2 = title == null ? "" : title;
        String text2 = text == null ? "" : text;
        if (title2.isEmpty() && text2.isEmpty()) {
            VSlog.d(TAG, "notification title and text is null or empty");
            return null;
        }
        jSONObject.put(key_title, title2);
        jSONObject.put(key_text, text2);
        int flags = notification.flags;
        jSONObject.put(key_isForeground, (flags & 64) != 0);
        jSONObject.put(key_ongoing, (flags & 2) != 0);
        jSONObject.put(key_clearable, (flags & 32) != 0);
        jSONObject.put("id", id);
        jSONObject.put(key_when, notification.when);
        jSONObject.put(key_intent, jsonObject_Intent);
        try {
            jSONObject.put(key_request_id, key);
            if (intent != null) {
                jsonObject_Intent.put("action", intent.getAction());
                Set<String> categories = intent.getCategories();
                if (categories != null) {
                    try {
                        Iterator<String> it = categories.iterator();
                        while (it.hasNext()) {
                            String category = it.next();
                            Iterator<String> it2 = it;
                            jsonArray_Categories.put(category);
                            it = it2;
                        }
                    } catch (JSONException e4) {
                        e = e4;
                        VSlog.e(TAG, "Change notification to json failed.", e.fillInStackTrace());
                        return jSONObject;
                    }
                }
                jsonObject_Intent.put(key_intent_categories, jsonArray_Categories);
                ComponentName componentName = intent.getComponent();
                if (componentName != null) {
                    jsonObject_Component.put(key_intent_component_className, componentName.getClassName());
                    jsonObject_Component.put("packageName", componentName.getPackageName());
                }
                jsonObject_Intent.put(key_intent_component, jsonObject_Component);
                try {
                    try {
                        intentUri = intent.toURI();
                    } catch (Exception e5) {
                        VSlog.e(TAG, "Intent to URI has a exception.", e5.fillInStackTrace());
                        intentUri = "";
                    }
                    jsonObject_Intent.put(key_intent_intentUri, intentUri);
                } catch (JSONException e6) {
                    e = e6;
                    VSlog.e(TAG, "Change notification to json failed.", e.fillInStackTrace());
                    return jSONObject;
                }
            }
        } catch (JSONException e7) {
            e = e7;
            VSlog.e(TAG, "Change notification to json failed.", e.fillInStackTrace());
            return jSONObject;
        }
        return jSONObject;
    }

    public void onUserSwitch(int userId) {
        synchronized (this.mNotificationClassifyLock) {
            if (this.mMultiUserAllowState.get(Integer.valueOf(userId)) != null) {
                this.mAllow = this.mMultiUserAllowState.get(Integer.valueOf(userId)).booleanValue();
            } else {
                this.mAllow = true;
                this.mMultiUserAllowState.put(Integer.valueOf(userId), Boolean.valueOf(this.mAllow));
                overrideXml();
            }
        }
        this.mCurrentUserId = userId;
        handleThirdAppState();
    }

    public void onUserChange(int userId, boolean added) {
        synchronized (this.mNotificationClassifyLock) {
            if (added) {
                this.mMultiUserAllowState.put(Integer.valueOf(userId), true);
            } else {
                this.mMultiUserAllowState.remove(Integer.valueOf(userId));
            }
        }
        overrideXml();
    }

    private String getAllowAttrKeyForUser(int userId) {
        return userId == 0 ? ALLOW : String.format("%s%s%d", ALLOW, ATTR_SPLIT, Integer.valueOf(userId));
    }

    private void parseAllowState(String name, String value) throws NumberFormatException {
        if (ALLOW.equals(name)) {
            this.mMultiUserAllowState.put(0, Boolean.valueOf(value));
            return;
        }
        String[] users = name.split(ATTR_SPLIT);
        if (ALLOW.equals(users[0]) && !TextUtils.isEmpty(users[1])) {
            try {
                int user = Integer.parseInt(users[1]);
                this.mMultiUserAllowState.put(Integer.valueOf(user), Boolean.valueOf(value));
            } catch (NumberFormatException e) {
                VSlog.e(TAG, "user id parse error, ignore it");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void writeXml(OutputStream stream, ArrayList<String> dstList, ArrayList<String> allowList) throws IllegalStateException, IOException, IllegalArgumentException {
        String str;
        int i;
        char c;
        XmlSerializer serializer = Xml.newSerializer();
        try {
            try {
                serializer.setOutput(stream, StandardCharsets.UTF_8.name());
                str = null;
                serializer.startDocument(null, true);
                serializer.startTag(null, CLASSIFY);
                for (Map.Entry<Integer, Boolean> entry : this.mMultiUserAllowState.entrySet()) {
                    serializer.attribute(null, getAllowAttrKeyForUser(entry.getKey().intValue()), Boolean.toString(entry.getValue().booleanValue()));
                }
                serializer.attribute(null, ALLOW, Boolean.toString(this.mAllow));
                i = 0;
            } catch (IOException e) {
                e = e;
                e.printStackTrace();
                return;
            }
        } catch (IOException e2) {
            e = e2;
        }
        while (true) {
            c = 0;
            if (i >= dstList.size()) {
                break;
            }
            try {
                String key = dstList.get(i);
                if (key != null && key.matches(REGEX)) {
                    String[] array = key.split(SEPARATOR_SPLIT);
                    serializer.startTag(null, "package");
                    serializer.attribute(null, "name", array[0]);
                    serializer.attribute(null, "uid", array[1]);
                    serializer.endTag(null, "package");
                }
                i++;
            } catch (IOException e3) {
                e = e3;
            }
            e = e3;
            e.printStackTrace();
            return;
        }
        int i2 = 0;
        while (i2 < allowList.size()) {
            try {
                String key2 = allowList.get(i2);
                if (key2 != null && key2.matches(REGEX)) {
                    String[] array2 = key2.split(SEPARATOR_SPLIT);
                    serializer.startTag(str, AIE);
                    serializer.attribute(null, "name", array2[c]);
                    serializer.attribute(null, "uid", array2[1]);
                    serializer.endTag(null, AIE);
                }
                i2++;
                str = null;
                c = 0;
            } catch (IOException e4) {
                e = e4;
            }
        }
        serializer.startTag(null, USEROM14);
        serializer.attribute(null, ISROM14, Boolean.toString(this.mOriginOsOver14));
        serializer.endTag(null, USEROM14);
        serializer.endTag(null, CLASSIFY);
        serializer.endDocument();
    }

    private void readXml(InputStream inputStream, ArrayList<String> dstList, ArrayList<String> allowList) throws XmlPullParserException, IOException {
        dstList.clear();
        try {
            try {
                try {
                    XmlPullParser parser = Xml.newPullParser();
                    parser.setInput(inputStream, null);
                    parser.getName();
                    for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                        String tag = parser.getName();
                        if (eventType == 2) {
                            if (CLASSIFY.equals(tag)) {
                                int attributeCount = parser.getAttributeCount();
                                for (int i = 0; i < attributeCount; i++) {
                                    String name = parser.getAttributeName(i);
                                    String value = parser.getAttributeValue(i);
                                    if (!TextUtils.isEmpty(name) && !TextUtils.isEmpty(value)) {
                                        parseAllowState(name, value);
                                    }
                                }
                                if (this.mMultiUserAllowState.get(Integer.valueOf(this.mCurrentUserId)) != null) {
                                    this.mAllow = this.mMultiUserAllowState.get(Integer.valueOf(this.mCurrentUserId)).booleanValue();
                                } else {
                                    this.mAllow = true;
                                }
                            }
                            if ("package".equals(tag) && parser.getAttributeValue(null, "name") != null && parser.getAttributeValue(null, "uid") != null) {
                                String pkg = parser.getAttributeValue(null, "name");
                                int uid = Integer.valueOf(parser.getAttributeValue(null, "uid")).intValue();
                                String key = toKey(pkg, uid);
                                if (key != null) {
                                    dstList.add(key);
                                }
                            }
                            if (AIE.equals(tag) && parser.getAttributeValue(null, "name") != null && parser.getAttributeValue(null, "uid") != null) {
                                String pkg2 = parser.getAttributeValue(null, "name");
                                int uid2 = Integer.valueOf(parser.getAttributeValue(null, "uid")).intValue();
                                String key2 = toKey(pkg2, uid2);
                                if (key2 != null) {
                                    allowList.add(key2);
                                }
                            }
                            if (USEROM14.equals(tag) && parser.getAttributeValue(null, ISROM14) != null) {
                                this.mOriginOsOver14 = Boolean.parseBoolean(parser.getAttributeValue(null, ISROM14));
                            }
                        }
                    }
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (IOException ioe) {
                    ioe.printStackTrace();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (XmlPullParserException e) {
                    e.printStackTrace();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                }
            } catch (Exception e2) {
            }
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Exception e3) {
                }
            }
            throw th;
        }
    }

    private String toKey(String pkg, int uid) {
        if (pkg != null) {
            return pkg + SEPARATOR + uid;
        }
        return null;
    }

    private static boolean safeBoolean(XmlPullParser parser, String att, boolean defValue) {
        String val = parser.getAttributeValue(null, att);
        return TextUtils.isEmpty(val) ? defValue : Boolean.valueOf(val).booleanValue();
    }

    private boolean preClassify(StatusBarNotification statusBarNotification, NotificationClassifiedInternal record) {
        int filterResult;
        if (statusBarNotification == null) {
            return false;
        }
        Notification n = statusBarNotification.getNotification();
        Bundle bundle = n.extras;
        if (n.internalType == 1 && record != null) {
            VSlog.d(TAG, "process notification for vPush");
            record.importance = -1;
            return true;
        }
        if (this.mNotificationIntelligentFilterManager.isNotificationNoNeedClassify(statusBarNotification.getPackageName()) && record != null && (filterResult = this.mNotificationIntelligentFilterManager.getTargetNotificationImportance(statusBarNotification)) != -101) {
            record.importance = filterResult;
            return true;
        }
        if (TextUtils.equals("true", n.extras.getString("com.vivo.luckyMoney", "false")) && record != null) {
            record.setImportance(3);
            VSlog.d(TAG, "key=" + statusBarNotification.getKey() + " is lucky money.");
            return true;
        }
        if (isProcessBarNotification(n) && record != null) {
            record.setImportance(-1);
            VSlog.d(TAG, "processbar notification.");
            return true;
        }
        if ((n.flags & 2) != 0 && record != null) {
            record.setImportance(-1);
            VSlog.d(TAG, "is ongoing notification.");
            return true;
        }
        if (n.internalType != 1 && isSystemAppNotification(statusBarNotification) && record != null) {
            record.setImportance(-1);
            VSlog.d(TAG, "is system app and not push notification.");
            return true;
        }
        String packageName = statusBarNotification.getPackageName();
        for (int i = 0; i < LOCAL_WHITE_LIST.length; i++) {
            if (LOCAL_WHITE_LIST[i].equals(packageName)) {
                VSlog.d(TAG, "in local white list");
                return true;
            }
        }
        return false;
    }

    private boolean isSystemAppNotification(StatusBarNotification n) {
        ApplicationInfo info = (ApplicationInfo) n.getNotification().extras.getParcelable("android.appInfo");
        if (info == null) {
            try {
                int userId = n.getUserId();
                info = this.packageManager.getApplicationInfoAsUser(n.getPackageName(), 0, userId == -1 ? 0 : userId);
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "pkg not found.", e);
            }
        }
        return (info == null || ((info.flags & 1) == 0 && (info.flags & 128) == 0)) ? false : true;
    }

    private boolean isTrueLuckyMoneyListener(Notification notification) {
        PendingIntent pendingIntent = notification.contentIntent;
        int TrueWechatValue = 0;
        long identity = Binder.clearCallingIdentity();
        try {
            try {
                VSlog.i(TAG, "isTrueLuckyMoneyListener_pendingIntent=" + pendingIntent.toString());
                Intent intent = pendingIntent.getIntent();
                if (intent != null) {
                    Bundle extras = intent.getExtras();
                    TrueWechatValue = extras.getInt(KEY_WECHAT_LUCKY_MONEY);
                }
                VSlog.i(TAG, "isTrueLuckyMoneyListener=" + TrueWechatValue);
            } catch (Exception e) {
                VSlog.e(TAG, "isTrueLuckyMoneyListener exception.", e.fillInStackTrace());
            }
            Binder.restoreCallingIdentity(identity);
            if (TrueWechatValue == MSG_TYPE_WECHAT_LUCKY_MONEY) {
                VSlog.i(TAG, "isTrueLuckyMoneyListener_valur=true");
                return true;
            }
            return false;
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(identity);
            throw th;
        }
    }

    private boolean isProcessBarNotification(Notification n) {
        if (n == null) {
            return false;
        }
        Bundle extras = n.extras;
        int max = extras.getInt("android.progressMax", 0);
        boolean ind = extras.getBoolean("android.progressIndeterminate");
        if (max == 0 && !ind) {
            return false;
        }
        return true;
    }

    public class NotificationClassifiedInternal {
        private String pkg;
        String serial;
        int version = -1;
        String type = "";
        String keyOfNotification = "";
        JSONObject jsonNotification = null;
        long notificationPostTime = 0;
        int importance = -1;

        public NotificationClassifiedInternal() {
        }

        public void setImportance(int importance) {
            this.importance = importance;
        }

        public int getImportance() {
            return this.importance;
        }

        public void setJsonNotification(JSONObject jsonNotification) {
            this.jsonNotification = jsonNotification;
        }

        public JSONObject getJsonNotification() {
            return this.jsonNotification;
        }

        public void setSerial(String serial) {
            this.serial = serial;
        }

        public String getSerial() {
            return this.serial;
        }

        public void setKeyOfNotification(String keyOfNotification) {
            this.keyOfNotification = keyOfNotification;
        }

        public String getKeyOfNotification() {
            return this.keyOfNotification;
        }

        public void setNotificationPostTime(long notificationPostTime) {
            this.notificationPostTime = notificationPostTime;
        }

        public long getNotificationPostTime() {
            return this.notificationPostTime;
        }

        public void setVersion(int version) {
            this.version = version;
        }

        public void setType(String type) {
            this.type = type;
        }

        public void setPkg(String pkg) {
            this.pkg = pkg;
        }

        public int getVersion() {
            return this.version;
        }

        public String getType() {
            return this.type;
        }

        public String getPkg() {
            return this.pkg;
        }

        public boolean equals(NotificationClassifiedInternal obj) {
            if (obj == null || this.keyOfNotification == null || !this.keyOfNotification.equals(obj.keyOfNotification) || this.notificationPostTime != obj.notificationPostTime) {
                return false;
            }
            return true;
        }
    }

    class RestrictionRule {
        private int lastClassifyResultOfPkg = -1;
        private long nextAllowTimeMillis = -1;
        ArrayList<Long> millisecondRecords = new ArrayList<>(NotificationClassifyManager.MAX_INVOKE_SERVICE_COUNT);

        RestrictionRule() {
        }

        public void registerInvokeService() {
            long now = SystemClock.elapsedRealtime();
            long last = now - NotificationClassifyManager.RESTRICTION_INTERVAL;
            Iterator<Long> iterator = this.millisecondRecords.iterator();
            while (iterator.hasNext()) {
                Long millisReocrd = iterator.next();
                if (millisReocrd.longValue() < last) {
                    iterator.remove();
                }
            }
            if (now < this.nextAllowTimeMillis) {
                return;
            }
            int size = this.millisecondRecords.size();
            if (size + 1 > NotificationClassifyManager.MAX_INVOKE_SERVICE_COUNT) {
                this.nextAllowTimeMillis = NotificationClassifyManager.SUSPEND_INVOKE_MILLISECONDS + now;
                this.millisecondRecords.clear();
            } else {
                this.millisecondRecords.add(Long.valueOf(now));
            }
        }

        public boolean isNeedSuspend() {
            long now = SystemClock.elapsedRealtime();
            return now < this.nextAllowTimeMillis;
        }

        public void setLastClassifyResultOfPkg(int importance) {
            this.lastClassifyResultOfPkg = importance;
        }

        public int getLastClassifyResultOfPkg() {
            return this.lastClassifyResultOfPkg;
        }

        public String toString() {
            long now = SystemClock.elapsedRealtime();
            long interval = this.nextAllowTimeMillis - now;
            return "rule(lastResult=" + this.lastClassifyResultOfPkg + " count=" + this.millisecondRecords.size() + " state=" + (interval < 0 ? NotificationClassifyManager.ALLOW : String.valueOf(interval) + " ms") + ")";
        }
    }

    public boolean isLuckyMoneyNoti(Notification n, String pkgName) {
        Bundle bundle = n.extras;
        CharSequence contentCharSequence = bundle.getCharSequence("android.text");
        String content = contentCharSequence == null ? null : contentCharSequence.toString();
        return "com.tencent.mm".equals(pkgName) && content != null && content.contains("[微信红包]") && isTrueLuckyMoneyListener(n);
    }
}
