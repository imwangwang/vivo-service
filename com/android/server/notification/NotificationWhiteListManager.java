package com.android.server.notification;

import android.app.ActivityManagerInternal;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.net.Uri;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtFeature;
import android.util.Xml;
import com.android.internal.util.FastXmlSerializer;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.notification.NotificationWhiteListManager;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.BiConsumer;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.AESUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NotificationWhiteListManager {
    private static final String ALLOW_MORE_NOTIFICATIONS_MANUAL_LIST = "/data/bbkcore/allow_more_notifications_manual_list.xml";
    private static final String ATTR_FORCE_DEFAULT_ALLOW = "forceDefaultAllow";
    private static final String ATTR_ITEM_ALLOW = "allow";
    private static final String ATTR_ITEM_ALLOW_MORE = "allowMore";
    private static final String ATTR_ITEM_FORCE_TAKE_EFFECT = "forceTakeEffect";
    private static final String ATTR_ITEM_JOIN_VIVO_PUSH = "joinVivoPush";
    private static final String ATTR_ITEM_NAME = "name";
    private static final String ATTR_JOIN_VPUSH_SDK = "joinVPushSDk";
    private static final String ATTR_MANUAL_ALLOW_MORE = "manualAllowMore";
    private static final String ATTR_MANUAL_SETTING = "manualSetting";
    private static final String ATTR_TAKE_EFFECT_SERIALS = "serials";
    private static final String ATTR_USER_HANDLE = "userHandle";
    private static final String DEFAULT_SYSTEM_OFF = "/system/etc/shield_list_system_off_bk.txt";
    private static final String DEFAULT_WHITE_LIST_FILE;
    private static final boolean IS_TARGET_VERSION = FtFeature.isFeatureSupport("vivo.software.new.notification.whitelist");
    private static final String JOIN_VIVO_PUSH_LIST = "/data/bbkcore/join_vivo_push_list.xml";
    private static final String LOCAL_WHITE_LIST_FILE = "/data/bbkcore/shield_list_server_bk_2.xml";
    private static final String MANUAL_SETTING_LIST_FILE = "/data/bbkcore/shield_list_manual_1.xml";
    private static final int MSG_STORE_MANUAL_SETTINGS = 100;
    private static final long OVERRIDE_MANUAL_LIST_DELAY = 3000;
    private static final String PUSH_VERSION = "5";
    private static final String PUSH_VERSION_KEY = "persist.vivo.push.version";
    private static final String SERIALS_LIST_SEPARATOR = ":";
    private static final String SERVER_WHITE_LIST = "/data/bbkcore/NotificationService_notification3_1.0.xml";
    private static final String TAG = "NotificationWhiteListManager";
    private static final String TAG_DEFAULT_ALLOW = "mDefaultAllow";
    private static final String TAG_DEFAULT_ALLOW_EX = "defaultAllowEx";
    private static final String TAG_ITEM = "item";
    private static final String TAG_ITEM_TEXT = "text";
    private static final String TAG_NOTIFICATION_MANUAL_POLICY = "notificationManual-policy";
    private static final String TAG_NOTIFICATION_OP_POLICY = "notificationOp-policy";
    private static final String TAG_NOTIFICATION_SYSTEM_POLICY = "notificationSystem-policy";
    private static final String TAG_PACKAGE_LIST = "packageList";
    private static final String TAG_SERIALS_LIST = "serialsList";
    private AbsConfigurationManager mAbsConfigurationManager;
    private final Context mContext;
    private final NotificationManagerService mNotificationManagerService;
    private final List<String> mPermissionException;
    private PermissionHelper mPermissionHelper;
    PackageManagerInternal mPmi;
    private final ReentrantReadWriteLock.ReadLock mReadLock;
    private final ReentrantReadWriteLock.WriteLock mWriteLock;
    private final ArrayMap<String, NotificationServerRule> mServerWhiteList = new ArrayMap<>();
    private final ArrayMap<Integer, ArrayMap<String, NotificationLocalState>> mLocalManualState = new ArrayMap<>();
    private ArrayMap<String, NotificationLocalState> mLocalManualStatesByUser = new ArrayMap<>();
    private final ArrayMap<String, NotificationServerRule> mSystemDefaultOffList = new ArrayMap<>();
    private final boolean mIsOverseasProduct = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private boolean mDefaultAllowForceTakeEffect = false;
    private boolean mDefaultAllow = this.mIsOverseasProduct;
    private boolean mPolicyInited = false;
    private int mCurrentUserId = UserHandle.myUserId();
    private List<String> mServerSerialList = null;
    private final List<String> mDefaultSerialList = new ArrayList(Arrays.asList(SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG, "OTHERS", "NEX", "X", "IQOO"));
    private final List<Object> mPendingList = new ArrayList();
    private final LoadXmlCallback mLoadManualCallback = new LoadXmlCallback() { // from class: com.android.server.notification.NotificationWhiteListManager.3
        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onTagLoad(String tagName, ContentValues attributes) {
            if (!TextUtils.isEmpty(tagName) && NotificationWhiteListManager.TAG_ITEM.equals(tagName)) {
                String pkg = attributes.getAsString("name");
                boolean manualSetting = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_MANUAL_SETTING, false);
                boolean manualAllowMore = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_MANUAL_ALLOW_MORE, false);
                boolean joinVPushSDK = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_JOIN_VPUSH_SDK, false);
                Integer userHandle = attributes.getAsInteger(NotificationWhiteListManager.ATTR_USER_HANDLE);
                int realUserId = NotificationWhiteListManager.this.mCurrentUserId;
                if (userHandle != null) {
                    realUserId = userHandle.intValue();
                }
                ArrayMap<String, NotificationLocalState> statesForUser = (ArrayMap) NotificationWhiteListManager.this.mLocalManualState.get(Integer.valueOf(realUserId));
                if (statesForUser == null) {
                    statesForUser = new ArrayMap<>();
                    NotificationWhiteListManager.this.mLocalManualState.put(Integer.valueOf(realUserId), statesForUser);
                }
                if (!TextUtils.isEmpty(pkg)) {
                    NotificationLocalState state = new NotificationLocalState();
                    state.switchedManual = manualSetting;
                    state.mJoinVPushSDK = joinVPushSDK;
                    state.switchedAllowMoreManual = manualAllowMore;
                    statesForUser.put(pkg, state);
                }
            }
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadFinished() {
            if (!NotificationWhiteListManager.this.mLocalManualState.isEmpty()) {
                NotificationWhiteListManager.this.checkoutManualList();
            }
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadError(Exception ex) {
            VSlog.d(NotificationWhiteListManager.TAG, "loading manual state error", ex);
        }
    };
    private final StoreXmlCallback mManualStoreCallback = new StoreXmlCallback() { // from class: com.android.server.notification.NotificationWhiteListManager.4
        @Override // com.android.server.notification.NotificationWhiteListManager.StoreXmlCallback
        public void onStoreFinish() {
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.StoreXmlCallback
        public void onStoreError(Exception ex) {
            VSlog.e(NotificationWhiteListManager.TAG, "storeManualSetting failed try again later");
        }
    };
    private final LoadXmlCallback mLoadDefaultWhiteListCallback = new LoadXmlCallback() { // from class: com.android.server.notification.NotificationWhiteListManager.5
        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onTagLoad(String tagName, ContentValues attributes) {
            if (tagName.equals(NotificationWhiteListManager.TAG_ITEM)) {
                String pkgName = attributes.getAsString("name");
                if (!TextUtils.isEmpty(pkgName) && NotificationWhiteListManager.this.parseRuleSerials(attributes)) {
                    NotificationServerRule rule = new NotificationServerRule();
                    rule.mAllow = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_ALLOW, false);
                    rule.mJoinVPush = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_JOIN_VIVO_PUSH, false);
                    rule.mAllowMore = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_ALLOW_MORE, false);
                    rule.mForceTakeEffect = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_FORCE_TAKE_EFFECT, false);
                    NotificationWhiteListManager.this.mServerWhiteList.put(pkgName, rule);
                }
            }
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadFinished() {
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadError(Exception ex) {
            VSlog.e(NotificationWhiteListManager.TAG, "load default data failed", ex);
        }
    };
    private final LoadXmlCallback mLoadSystemDefaultOffCallback = new LoadXmlCallback() { // from class: com.android.server.notification.NotificationWhiteListManager.6
        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onTagLoad(String tagName, ContentValues attributes) {
            if (tagName.equals(NotificationWhiteListManager.TAG_ITEM)) {
                String pkgName = attributes.getAsString("name");
                if (!TextUtils.isEmpty(pkgName) && NotificationWhiteListManager.this.parseRuleSerials(attributes)) {
                    NotificationServerRule rule = new NotificationServerRule();
                    rule.mAllow = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_ALLOW, false);
                    rule.mForceTakeEffect = NotificationWhiteListManager.safeBoolean(attributes, NotificationWhiteListManager.ATTR_ITEM_FORCE_TAKE_EFFECT, false);
                    NotificationWhiteListManager.this.mSystemDefaultOffList.put(pkgName, rule);
                }
            }
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadFinished() {
        }

        @Override // com.android.server.notification.NotificationWhiteListManager.LoadXmlCallback
        public void onLoadError(Exception ex) {
            VSlog.e(NotificationWhiteListManager.TAG, "load default system off failed", ex);
        }
    };
    private final int mTypeSwitchManual = 0;
    private final int mTypeSwitchAllowMoreManual = 1;
    private final int mTypeJoinVPushSDK = 2;
    private final Handler mNotificationIoHandler = new Handler(UnifiedConfigThread.getHandler().getLooper());

    private interface LoadXmlCallback {
        void onLoadError(Exception exc);

        void onLoadFinished();

        void onTagLoad(String str, ContentValues contentValues);
    }

    private interface StoreXmlCallback {
        void onStoreError(Exception exc);

        void onStoreFinish();
    }

    static {
        DEFAULT_WHITE_LIST_FILE = IS_TARGET_VERSION ? "/system/etc/shield_list_server_bk_3.txt" : "/system/etc/shield_list_server_bk_2.xml";
    }

    public NotificationWhiteListManager(Context context, NotificationManagerService notificationManagerService, PreferencesHelper preferencesHelper) {
        this.mContext = context;
        this.mNotificationManagerService = notificationManagerService;
        ReentrantReadWriteLock mLock = new ReentrantReadWriteLock();
        this.mReadLock = mLock.readLock();
        this.mWriteLock = mLock.writeLock();
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.mAbsConfigurationManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
        }
        this.mPermissionException = Arrays.asList(context.getResources().getStringArray(50725042));
    }

    public void onStart(PermissionHelper helper) {
        SystemProperties.set(PUSH_VERSION_KEY, "5");
        this.mNotificationIoHandler.post(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onStart$0();
            }
        });
        if (IS_TARGET_VERSION) {
            Settings.System.putInt(this.mNotificationManagerService.getContext().getContentResolver(), "vivo_notification_permission_request", 1);
        }
        this.mPermissionHelper = helper;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStart$0() {
        if (this.mAbsConfigurationManager != null) {
            this.mAbsConfigurationManager.registerObserver(this.mAbsConfigurationManager.getContentValuesList(SERVER_WHITE_LIST, TAG_NOTIFICATION_OP_POLICY), new ConfigurationObserver() { // from class: com.android.server.notification.NotificationWhiteListManager.1
                public void onConfigChange(String file, String name) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(NotificationWhiteListManager.TAG, " onConfigChange");
                    }
                    NotificationWhiteListManager.this.loadUnifiedConfigAsync();
                }
            });
            if (IS_TARGET_VERSION) {
                this.mAbsConfigurationManager.registerObserver(this.mAbsConfigurationManager.getContentValuesList(SERVER_WHITE_LIST, TAG_NOTIFICATION_SYSTEM_POLICY), new ConfigurationObserver() { // from class: com.android.server.notification.NotificationWhiteListManager.2
                    public void onConfigChange(String file, String name) {
                        if (NotificationManagerService.DBG) {
                            VSlog.d(NotificationWhiteListManager.TAG, " onConfigChange system off");
                        }
                        NotificationWhiteListManager.this.loadUnifiedConfigAsync();
                    }
                });
            }
        }
    }

    public void saveSwitchedManualItem(String pkg, int uid) {
        int userHandle = UserHandle.getUserId(uid);
        this.mWriteLock.lock();
        if (this.mPolicyInited) {
            ArrayMap<String, NotificationLocalState> statesForUser = this.mLocalManualState.get(Integer.valueOf(userHandle));
            if (statesForUser == null) {
                statesForUser = new ArrayMap<>();
                this.mLocalManualState.put(Integer.valueOf(userHandle), statesForUser);
            }
            NotificationLocalState state = statesForUser.get(pkg);
            if (this.mPolicyInited && (state == null || !state.switchedManual)) {
                if (state == null) {
                    state = new NotificationLocalState();
                }
                state.switchedManual = true;
                statesForUser.put(pkg, state);
                storeLocalManualState();
            }
        } else {
            this.mPendingList.add(pkg);
            this.mPendingList.add(Integer.valueOf(userHandle));
            this.mPendingList.add("manual");
        }
        this.mWriteLock.unlock();
    }

    void saveAllowMoreManualItem(String pkg, int uid) {
        int userHandle = UserHandle.getUserId(uid);
        this.mWriteLock.lock();
        if (this.mPolicyInited) {
            ArrayMap<String, NotificationLocalState> statesForUser = this.mLocalManualState.get(Integer.valueOf(userHandle));
            if (statesForUser == null) {
                statesForUser = new ArrayMap<>();
                this.mLocalManualState.put(Integer.valueOf(userHandle), statesForUser);
            }
            NotificationLocalState state = statesForUser.get(pkg);
            if (this.mPolicyInited && (state == null || !state.switchedAllowMoreManual)) {
                if (state == null) {
                    state = new NotificationLocalState();
                }
                state.switchedAllowMoreManual = true;
                statesForUser.put(pkg, state);
                storeLocalManualState();
            }
        } else {
            this.mPendingList.add(pkg);
            this.mPendingList.add(Integer.valueOf(userHandle));
            this.mPendingList.add(ATTR_ITEM_ALLOW_MORE);
        }
        this.mWriteLock.unlock();
    }

    private void storeLocalManualState() {
        this.mNotificationIoHandler.removeMessages(100);
        Message msg = this.mNotificationIoHandler.obtainMessage(100);
        msg.setCallback(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws IllegalStateException, IOException, IllegalArgumentException {
                this.f$0.lambda$storeLocalManualState$1();
            }
        });
        this.mNotificationIoHandler.sendMessageDelayed(msg, OVERRIDE_MANUAL_LIST_DELAY);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$storeLocalManualState$1() throws IllegalStateException, IOException, IllegalArgumentException {
        this.mReadLock.lock();
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "store manual state");
        }
        List<ContentValues> arrayList = new ArrayList<>(this.mLocalManualState.size());
        for (Map.Entry<Integer, ArrayMap<String, NotificationLocalState>> statesForUsers : this.mLocalManualState.entrySet()) {
            int userHandle = statesForUsers.getKey().intValue();
            ArrayMap<String, NotificationLocalState> stateForUser = statesForUsers.getValue();
            if (stateForUser != null) {
                for (Map.Entry<String, NotificationLocalState> stateEntry : statesForUsers.getValue().entrySet()) {
                    ContentValues stateValue = new ContentValues();
                    NotificationLocalState state = stateEntry.getValue();
                    if (!TextUtils.isEmpty(stateEntry.getKey()) && state != null) {
                        stateValue.put("name", stateEntry.getKey());
                        stateValue.put(ATTR_JOIN_VPUSH_SDK, Boolean.valueOf(state.mJoinVPushSDK));
                        stateValue.put(ATTR_MANUAL_SETTING, Boolean.valueOf(state.switchedManual));
                        stateValue.put(ATTR_MANUAL_ALLOW_MORE, Boolean.valueOf(state.switchedAllowMoreManual));
                        stateValue.put(ATTR_USER_HANDLE, Integer.valueOf(userHandle));
                        arrayList.add(stateValue);
                    }
                }
            }
        }
        Map<String, List<ContentValues>> attrItems = new HashMap<>(1);
        attrItems.put(TAG_ITEM, arrayList);
        XmlLSHelper.storeXml(MANUAL_SETTING_LIST_FILE, TAG_NOTIFICATION_MANUAL_POLICY, attrItems, this.mManualStoreCallback);
        this.mReadLock.unlock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkoutManualList() {
        this.mWriteLock.lock();
        PackageManager pm = this.mContext.getPackageManager();
        for (Map.Entry<Integer, ArrayMap<String, NotificationLocalState>> statesForUsers : this.mLocalManualState.entrySet()) {
            int userHandle = statesForUsers.getKey().intValue();
            ArrayMap<String, NotificationLocalState> stateForUser = statesForUsers.getValue();
            if (stateForUser != null) {
                int size = stateForUser.size();
                for (int index = size - 1; index >= 0; index--) {
                    String pkg = stateForUser.keyAt(index);
                    try {
                        pm.getApplicationInfoAsUser(pkg, 256, userHandle);
                    } catch (PackageManager.NameNotFoundException e) {
                        if (NotificationManagerService.DBG) {
                            VSlog.d(TAG, "checkout " + pkg + " NameNotFoundException");
                        }
                        stateForUser.remove(pkg);
                    }
                }
            }
        }
        this.mWriteLock.unlock();
    }

    public void onSystemReady() {
        this.mNotificationIoHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() throws IOException {
                this.f$0.lambda$onSystemReady$2();
            }
        }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSystemReady$2() throws IOException {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "Post initWhiteList!");
        }
        initWhiteList();
    }

    void initWhiteList() throws IOException {
        ActivityManagerInternal activityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        if (activityManagerInternal != null) {
            this.mCurrentUserId = activityManagerInternal.getCurrentUserId();
        }
        this.mWriteLock.lock();
        this.mLocalManualState.put(Integer.valueOf(this.mCurrentUserId), this.mLocalManualStatesByUser);
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "initWhiteList");
        }
        XmlLSHelper.loadXml(MANUAL_SETTING_LIST_FILE, this.mLoadManualCallback);
        applyPendingAction();
        if (this.mLocalManualStatesByUser.isEmpty() && this.mLocalManualState.size() == 1) {
            initLocalManualFromOldFile();
        }
        loadUnifiedConfig(false);
        if (this.mServerWhiteList.isEmpty() && !FtBuild.isOverSeas()) {
            if (NotificationManagerService.DBG) {
                VSlog.d(TAG, "initWhiteList , server white list empty");
            }
            if (!IS_TARGET_VERSION) {
                XmlLSHelper.loadXml(LOCAL_WHITE_LIST_FILE, this.mLoadDefaultWhiteListCallback);
            }
            if (this.mServerWhiteList.isEmpty()) {
                XmlLSHelper.loadXml(DEFAULT_WHITE_LIST_FILE, this.mLoadDefaultWhiteListCallback);
            }
        }
        if (this.mSystemDefaultOffList.isEmpty() && !FtBuild.isOverSeas()) {
            XmlLSHelper.loadXml(DEFAULT_SYSTEM_OFF, this.mLoadSystemDefaultOffCallback);
        }
        applyDefaultSystemPermissionLocked();
        this.mPolicyInited = true;
        this.mWriteLock.unlock();
    }

    private void applyPendingAction() {
        if (!this.mPendingList.isEmpty()) {
            int size = this.mPendingList.size();
            boolean hasChange = false;
            for (int i = 0; i < size; i += 3) {
                String pkg = this.mPendingList.get(i).toString();
                int userHandle = ((Integer) this.mPendingList.get(i + 1)).intValue();
                String action = this.mPendingList.get(i + 2).toString();
                if (!TextUtils.isEmpty(pkg) && userHandle >= 0 && !TextUtils.isEmpty(action)) {
                    ArrayMap<String, NotificationLocalState> statesByUser = this.mLocalManualState.get(Integer.valueOf(userHandle));
                    if (statesByUser == null) {
                        statesByUser = new ArrayMap<>();
                        this.mLocalManualState.put(Integer.valueOf(userHandle), statesByUser);
                    }
                    NotificationLocalState target = statesByUser.get(pkg);
                    if (target == null) {
                        target = new NotificationLocalState();
                        statesByUser.put(pkg, target);
                    }
                    if (action.equals(ATTR_ITEM_ALLOW_MORE) && !target.switchedAllowMoreManual) {
                        target.switchedAllowMoreManual = true;
                        hasChange = true;
                    } else if (action.equals("manual") && !target.switchedManual) {
                        target.switchedManual = true;
                        hasChange = true;
                    }
                }
            }
            if (hasChange) {
                storeLocalManualState();
            }
        }
    }

    private void applyDefaultSystemPermissionLocked() {
        this.mSystemDefaultOffList.forEach(new BiConsumer() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda6
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$applyDefaultSystemPermissionLocked$3((String) obj, (NotificationWhiteListManager.NotificationServerRule) obj2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyDefaultSystemPermissionLocked$3(String pkg, NotificationServerRule rule) {
        ApplicationInfo info;
        if (!this.mPermissionHelper.isPermissionUserSet(pkg, this.mCurrentUserId) && rule != null && !rule.mAllow && (info = getPackageManagerInternal().getApplicationInfo(pkg, 0L, 1000, this.mCurrentUserId)) != null && setNotificationsEnabledForPackageVivo(pkg, info.uid, false)) {
            this.mPermissionHelper.removeGrantedByDefaultFlag(pkg, info.uid);
        }
    }

    private PackageManagerInternal getPackageManagerInternal() {
        if (this.mPmi == null) {
            this.mPmi = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        }
        return this.mPmi;
    }

    private void loadUnifiedConfig(boolean update) {
        ContentValues contents;
        this.mWriteLock.lock();
        ContentValuesList rulesFromServer = loadDataByConfigurationManager(SERVER_WHITE_LIST, TAG_NOTIFICATION_OP_POLICY);
        if (rulesFromServer != null && !rulesFromServer.isEmpty()) {
            this.mServerWhiteList.clear();
            this.mServerSerialList = null;
            HashMap<String, ContentValues> valuesHashMap = new HashMap<>(rulesFromServer.getValues());
            if (valuesHashMap.containsKey(TAG_SERIALS_LIST) && (contents = valuesHashMap.get(TAG_SERIALS_LIST)) != null && !TextUtils.isEmpty(contents.getAsString(TAG_SERIALS_LIST))) {
                String list = contents.getAsString(TAG_SERIALS_LIST);
                this.mServerSerialList = Arrays.asList(list.split(":"));
                int size = this.mServerSerialList.size();
                for (int index = size - 1; index >= 0; index--) {
                    if (TextUtils.isEmpty(this.mServerSerialList.get(index))) {
                        this.mServerSerialList.remove(index);
                    }
                }
                if (this.mServerSerialList.size() == 0) {
                    this.mServerSerialList = null;
                }
                valuesHashMap.remove(TAG_SERIALS_LIST);
            }
            for (Map.Entry<String, ContentValues> item : valuesHashMap.entrySet()) {
                String pkg = item.getKey();
                ContentValues contents2 = item.getValue();
                if (!TextUtils.isEmpty(item.getKey()) && contents2 != null) {
                    if (TAG_DEFAULT_ALLOW.equals(pkg) && !this.mIsOverseasProduct) {
                        this.mDefaultAllow = safeBoolean(contents2, TAG_DEFAULT_ALLOW, this.mDefaultAllow);
                        this.mDefaultAllowForceTakeEffect = safeBoolean(contents2, ATTR_FORCE_DEFAULT_ALLOW, this.mDefaultAllowForceTakeEffect);
                    } else if (TAG_DEFAULT_ALLOW_EX.equals(pkg) && this.mIsOverseasProduct) {
                        this.mDefaultAllow = safeBoolean(contents2, TAG_DEFAULT_ALLOW_EX, this.mDefaultAllow);
                        this.mDefaultAllowForceTakeEffect = safeBoolean(contents2, ATTR_FORCE_DEFAULT_ALLOW, this.mDefaultAllowForceTakeEffect);
                    } else {
                        boolean isRuleForThisSerial = parseRuleSerials(contents2);
                        if (isRuleForThisSerial) {
                            NotificationServerRule newRule = new NotificationServerRule();
                            newRule.mAllow = safeBoolean(contents2, pkg, this.mDefaultAllow);
                            newRule.mAllowMore = safeBoolean(contents2, ATTR_ITEM_ALLOW_MORE, this.mDefaultAllow);
                            newRule.mJoinVPush = safeBoolean(contents2, ATTR_ITEM_JOIN_VIVO_PUSH, false);
                            newRule.mForceTakeEffect = safeBoolean(contents2, ATTR_ITEM_FORCE_TAKE_EFFECT, false);
                            this.mServerWhiteList.put(pkg, newRule);
                        }
                    }
                }
            }
        }
        loadSystemOffPkg(SERVER_WHITE_LIST);
        this.mWriteLock.unlock();
        if (update) {
            applyAllowListIfNeed();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean parseRuleSerials(ContentValues contents) {
        String serverSerial = contents.getAsString(ATTR_TAKE_EFFECT_SERIALS);
        if (TextUtils.isEmpty(serverSerial)) {
            return false;
        }
        List<String> serverSerialList = Arrays.asList(serverSerial.split(":"));
        String localSerial = FtBuild.getProductSeries();
        if (serverSerialList.contains(SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG) || serverSerialList.contains(localSerial)) {
            return true;
        }
        List<String> configSerials = this.mServerSerialList != null ? this.mServerSerialList : this.mDefaultSerialList;
        if (configSerials.contains(localSerial)) {
            return false;
        }
        return serverSerialList.contains("OTHERS");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadUnifiedConfigAsync$4() {
        loadUnifiedConfig(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadUnifiedConfigAsync() {
        this.mNotificationIoHandler.post(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$loadUnifiedConfigAsync$4();
            }
        });
    }

    public void onUserSwitched(int userId) {
        if (this.mPolicyInited && userId != this.mCurrentUserId) {
            this.mWriteLock.lock();
            this.mCurrentUserId = userId;
            if (this.mLocalManualState.get(Integer.valueOf(this.mCurrentUserId)) == null) {
                this.mLocalManualStatesByUser = new ArrayMap<>();
                this.mLocalManualState.put(Integer.valueOf(this.mCurrentUserId), this.mLocalManualStatesByUser);
                applyAllowListIfNeed();
            } else {
                this.mLocalManualStatesByUser = this.mLocalManualState.get(Integer.valueOf(userId));
            }
            this.mWriteLock.unlock();
        }
    }

    public void onUserChanged(int userId, boolean added) {
        if (this.mPolicyInited && !added) {
            this.mWriteLock.lock();
            ArrayMap<String, NotificationLocalState> trulyMoved = this.mLocalManualState.remove(Integer.valueOf(userId));
            if (trulyMoved != null) {
                storeLocalManualState();
            }
            this.mWriteLock.unlock();
        }
    }

    private void loadSystemOffPkg(String fileName) {
        this.mWriteLock.lock();
        ContentValuesList defaultOffRules = loadDataByConfigurationManager(fileName, TAG_NOTIFICATION_SYSTEM_POLICY);
        if (defaultOffRules != null && !defaultOffRules.isEmpty()) {
            this.mSystemDefaultOffList.clear();
            for (Map.Entry<String, ContentValues> item : defaultOffRules.getValues().entrySet()) {
                String pkg = item.getKey();
                ContentValues contents = item.getValue();
                if (!TextUtils.isEmpty(pkg) && contents != null && !contents.isEmpty() && parseRuleSerials(contents)) {
                    NotificationServerRule rule = new NotificationServerRule();
                    rule.mAllow = safeBoolean(contents, ATTR_ITEM_ALLOW, this.mDefaultAllow);
                    rule.mForceTakeEffect = safeBoolean(contents, ATTR_ITEM_FORCE_TAKE_EFFECT, false);
                    this.mSystemDefaultOffList.put(pkg, rule);
                }
            }
        }
        this.mWriteLock.unlock();
    }

    private ContentValuesList loadDataByConfigurationManager(String fileName, String tag) {
        if (this.mAbsConfigurationManager != null) {
            return this.mAbsConfigurationManager.getContentValuesList(fileName, tag);
        }
        return null;
    }

    private void applyAllowListIfNeed() {
        this.mReadLock.lock();
        applyDefaultSystemPermissionLocked();
        if (!this.mServerWhiteList.isEmpty()) {
            this.mServerWhiteList.forEach(new BiConsumer() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda3
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$applyAllowListIfNeed$5((String) obj, (NotificationWhiteListManager.NotificationServerRule) obj2);
                }
            });
        }
        this.mReadLock.unlock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyAllowListIfNeed$5(String pkg, NotificationServerRule serverRule) {
        ApplicationInfo info;
        if (serverRule != null && serverRule.mAllow && serverRule.mForceTakeEffect && (info = getPackageManagerInternal().getApplicationInfo(pkg, 0L, 1000, this.mCurrentUserId)) != null) {
            setNotificationsEnabledForPackageVivo(pkg, info.uid, true);
        }
    }

    private boolean setNotificationsEnabledForPackageVivo(String pkg, int uid, boolean enabled) {
        this.mNotificationManagerService.checkCallerIsSystem();
        if (NotificationManagerService.DBG) {
            VSlog.v(TAG, (enabled ? "en" : "dis") + "abling notifications for " + pkg);
        }
        boolean currentEnabled = this.mPermissionHelper.hasPermission(uid);
        if (currentEnabled == enabled || this.mPermissionHelper.isPermissionUserSet(pkg, UserHandle.getUserId(uid))) {
            return false;
        }
        this.mPermissionHelper.setNotificationPermission(pkg, UserHandle.getUserId(uid), enabled, false);
        if (!enabled) {
            this.mNotificationManagerService.cancelAllNotificationsInt(Process.myUid(), Process.myPid(), pkg, (String) null, 0, 0, UserHandle.getUserId(uid), 7);
            return true;
        }
        return true;
    }

    void checkWhenAppInstalled(Intent intent) {
        Uri uri;
        final String pkgName;
        final int uid;
        String action = intent.getAction();
        if (!"android.intent.action.PACKAGE_ADDED".equals(action) || (uri = intent.getData()) == null || (pkgName = uri.getSchemeSpecificPart()) == null || (uid = intent.getIntExtra("android.intent.extra.UID", -1)) == -1) {
            return;
        }
        try {
            if (grantNotificationPermissionIfNeed(pkgName, uid)) {
                this.mNotificationManagerService.handleSavePolicyFile();
            }
        } catch (Exception e) {
            VSlog.e(TAG, "failed to grant notification permission for " + pkgName + " " + uid + ", try again once, " + e.getMessage());
            this.mNotificationIoHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$checkWhenAppInstalled$6(pkgName, uid);
                }
            }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkWhenAppInstalled$6(String pkgName, int uid) {
        try {
            if (grantNotificationPermissionIfNeed(pkgName, uid)) {
                this.mNotificationManagerService.handleSavePolicyFile();
            }
        } catch (Exception ex) {
            VSlog.e(TAG, "failed to grant notification permission for " + pkgName + " " + uid + ", ignore it, " + ex.getMessage());
        }
    }

    void checkWhenAppUninstalled(Intent intent, int changedUserId) {
        Uri uri;
        if (changedUserId != 999 && (uri = intent.getData()) != null) {
            String pkgName = uri.getSchemeSpecificPart();
            if (!TextUtils.isEmpty(pkgName)) {
                this.mWriteLock.lock();
                NotificationLocalState state = this.mLocalManualStatesByUser.remove(pkgName);
                this.mWriteLock.unlock();
                if (state != null) {
                    storeLocalManualState();
                }
            }
        }
    }

    boolean hasJoinVivoPush(String pkg) {
        this.mReadLock.lock();
        boolean hasJoin = false;
        if (!TextUtils.isEmpty(pkg)) {
            NotificationServerRule rule = this.mServerWhiteList.get(pkg);
            NotificationLocalState state = this.mLocalManualStatesByUser.get(pkg);
            hasJoin = (rule != null && rule.mJoinVPush) || (state != null && state.mJoinVPushSDK);
        }
        this.mReadLock.unlock();
        return hasJoin;
    }

    void joinVivoPushInternal(String pkg) {
    }

    private void initLocalManualFromOldFile() throws IOException {
        if (NotificationManagerService.DBG) {
            VSlog.d(TAG, "initLocalManualFromOldFile");
        }
        ArrayList<String> joinVivoPushAppsFromSdk = new ArrayList<>();
        ArrayList<String> allowMoreAppsByManual = new ArrayList<>();
        ArrayList<String> manualSettingList = new ArrayList<>();
        getWhiteListFromTextFile(MANUAL_SETTING_LIST_FILE, manualSettingList, true);
        getWhiteListFromTextFile(ALLOW_MORE_NOTIFICATIONS_MANUAL_LIST, allowMoreAppsByManual, true);
        getWhiteListFromTextFile(JOIN_VIVO_PUSH_LIST, joinVivoPushAppsFromSdk, true);
        loadManualStateFromOldList(joinVivoPushAppsFromSdk, 2);
        loadManualStateFromOldList(allowMoreAppsByManual, 1);
        loadManualStateFromOldList(manualSettingList, 0);
        checkoutManualList();
        storeLocalManualState();
    }

    @Deprecated
    private void loadManualStateFromOldList(ArrayList<String> originList, int type) {
        Iterator<String> it = originList.iterator();
        while (it.hasNext()) {
            String pkg = it.next();
            if (!TextUtils.isEmpty(pkg)) {
                NotificationLocalState state = this.mLocalManualStatesByUser.get(pkg);
                if (state == null) {
                    state = new NotificationLocalState();
                }
                switch (type) {
                    case 0:
                        state.switchedManual = true;
                        break;
                    case 1:
                        state.switchedAllowMoreManual = true;
                        break;
                    case 2:
                        state.mJoinVPushSDK = true;
                        break;
                }
                this.mLocalManualStatesByUser.put(pkg, state);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:51:0x0105  */
    /* JADX WARN: Removed duplicated region for block: B:83:? A[RETURN, SYNTHETIC] */
    @java.lang.Deprecated
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean getWhiteListFromTextFile(java.lang.String r12, java.util.ArrayList<java.lang.String> r13, boolean r14) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 379
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.notification.NotificationWhiteListManager.getWhiteListFromTextFile(java.lang.String, java.util.ArrayList, boolean):boolean");
    }

    void dump(PrintWriter pw) {
        this.mReadLock.lock();
        int N = this.mServerWhiteList.size();
        if (N > 0) {
            pw.println(" allowed noti apps:");
            for (Map.Entry<String, NotificationServerRule> entry : this.mServerWhiteList.entrySet()) {
                if (entry.getValue() != null) {
                    StringBuilder builder = new StringBuilder();
                    builder.append("pkgInfo :" + entry.getKey());
                    if (entry.getValue().mJoinVPush) {
                        builder.append(" support JoinVPush ");
                    }
                    if (entry.getValue().mAllow) {
                        builder.append(" default noti switch open");
                    }
                    pw.println(builder.toString());
                }
            }
            pw.println("  ");
        }
        int N2 = this.mLocalManualState.size();
        if (N2 > 0) {
            pw.println("  local manual state:");
            for (Map.Entry<String, NotificationLocalState> entry2 : this.mLocalManualStatesByUser.entrySet()) {
                NotificationLocalState state = entry2.getValue();
                if (state != null) {
                    pw.println(String.format("    %s joinVPushSDK:%s shieldListManual:%s allowMoreAppsByManual:%s", entry2.getKey(), Boolean.valueOf(state.mJoinVPushSDK), Boolean.valueOf(state.switchedManual), Boolean.valueOf(state.switchedAllowMoreManual)));
                }
            }
            pw.println("  ");
        }
        this.mReadLock.unlock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean safeBoolean(ContentValues contentValues, String key, boolean defValue) {
        Boolean res = contentValues.getAsBoolean(key);
        return res != null ? res.booleanValue() : defValue;
    }

    public boolean grantNotificationPermissionIfNeed(String pkg, int uid) {
        NotificationServerRule rule;
        this.mReadLock.lock();
        boolean result = false;
        try {
            if (!TextUtils.isEmpty(pkg) && ((this.mServerWhiteList.containsKey(pkg) || this.mPermissionException.contains(pkg)) && (((rule = this.mServerWhiteList.get(pkg)) != null && rule.mAllow) || this.mPermissionException.contains(pkg)))) {
                result = setNotificationsEnabledForPackageVivo(pkg, uid, true);
            }
            return result;
        } finally {
            this.mReadLock.unlock();
        }
    }

    public void forceReapplyWhiteList() {
        if (this.mPolicyInited) {
            applyAllowListIfNeed();
            VSlog.d(TAG, "reapply successully");
        } else {
            this.mNotificationIoHandler.postDelayed(new Runnable() { // from class: com.android.server.notification.NotificationWhiteListManager$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.forceReapplyWhiteList();
                }
            }, 10000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class NotificationServerRule {
        boolean mAllow;
        boolean mAllowMore;
        boolean mForceTakeEffect;
        boolean mJoinVPush;

        private NotificationServerRule() {
        }
    }

    private static final class NotificationLocalState {
        boolean mJoinVPushSDK;
        boolean switchedAllowMoreManual;
        boolean switchedManual;

        private NotificationLocalState() {
        }
    }

    private static final class XmlLSHelper {
        private XmlLSHelper() {
        }

        static void loadXml(String filePath, LoadXmlCallback callback) throws IOException {
            String xmlString = readByBufferedReader(filePath);
            if (!TextUtils.isEmpty(xmlString)) {
                try {
                    ByteArrayInputStream inputStream = new ByteArrayInputStream(xmlString.getBytes());
                    try {
                        XmlPullParser parser = Xml.newPullParser();
                        parser.setInput(inputStream, null);
                        parser.getName();
                        ContentValues cv = new ContentValues();
                        for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
                            String tag = parser.getName();
                            if (eventType == 2) {
                                int attrCount = parser.getAttributeCount();
                                cv = new ContentValues(attrCount);
                                for (int i = 0; i < attrCount; i++) {
                                    cv.put(parser.getAttributeName(i), parser.getAttributeValue(i));
                                }
                            } else if (eventType == 4) {
                                cv.put(NotificationWhiteListManager.TAG_ITEM_TEXT, parser.getText());
                            } else if (eventType == 3) {
                                callback.onTagLoad(tag, cv);
                            }
                        }
                        callback.onLoadFinished();
                        inputStream.close();
                    } catch (Throwable th) {
                        try {
                            inputStream.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                } catch (IOException | XmlPullParserException e) {
                    callback.onLoadError(e);
                }
            }
        }

        private static String readByBufferedReader(String filePath) throws IOException {
            File file = new File(filePath);
            if (!file.exists()) {
                return null;
            }
            StringBuffer buffer = null;
            boolean errorHappened = false;
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
                while (true) {
                    try {
                        String line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        }
                        if (buffer == null) {
                            buffer = new StringBuffer();
                        }
                        buffer.append(line).append("\n");
                    } finally {
                    }
                }
                bufferedReader.close();
            } catch (Exception e) {
                VSlog.e(NotificationWhiteListManager.TAG, "Buffered Reader failed! " + e.getMessage());
                errorHappened = true;
            }
            if (errorHappened || buffer == null || TextUtils.isEmpty(buffer.toString())) {
                return null;
            }
            String result = buffer.toString();
            String decryptedResult = AESUtils.aesDecryptForP(result);
            if (!TextUtils.isEmpty(decryptedResult)) {
                return decryptedResult;
            }
            return result;
        }

        static void storeXml(String filePath, String rootTag, Map<String, List<ContentValues>> xmlItems, StoreXmlCallback callback) throws IllegalStateException, IOException, IllegalArgumentException {
            Iterator<Map.Entry<String, List<ContentValues>>> it;
            if (TextUtils.isEmpty(rootTag) || xmlItems == null || xmlItems.isEmpty()) {
                VSlog.d(NotificationWhiteListManager.TAG, "store data with empty tag or empty values");
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            File dstFile = new File(filePath);
            if (!dstFile.exists()) {
                try {
                    dstFile.createNewFile();
                } catch (IOException e) {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(NotificationWhiteListManager.TAG, "createNewFile failed " + filePath);
                    }
                }
            }
            FastXmlSerializer fastXmlSerializer = new FastXmlSerializer();
            try {
                fastXmlSerializer.setOutput(baos, StandardCharsets.UTF_8.name());
                String str = null;
                fastXmlSerializer.startDocument(null, true);
                fastXmlSerializer.startTag(null, rootTag);
                Iterator<Map.Entry<String, List<ContentValues>>> it2 = xmlItems.entrySet().iterator();
                while (it2.hasNext()) {
                    Map.Entry<String, List<ContentValues>> entry = it2.next();
                    if (entry.getValue() == null) {
                        it = it2;
                    } else {
                        List<ContentValues> attributes = entry.getValue();
                        String itemTag = entry.getKey();
                        int itemCount = attributes.size();
                        int i = 0;
                        while (i < itemCount) {
                            ContentValues itemAttr = attributes.get(i);
                            fastXmlSerializer.startTag(str, itemTag);
                            for (String key : itemAttr.keySet()) {
                                fastXmlSerializer.attribute(null, key, itemAttr.getAsString(key));
                                it2 = it2;
                                entry = entry;
                            }
                            fastXmlSerializer.endTag(null, itemTag);
                            i++;
                            it2 = it2;
                            entry = entry;
                            str = null;
                        }
                        it = it2;
                    }
                    it2 = it;
                    str = null;
                }
                fastXmlSerializer.endTag(null, rootTag);
                fastXmlSerializer.endDocument();
            } catch (IOException e2) {
                callback.onStoreError(e2);
            }
            try {
                BufferedWriter bufferedWriter = new BufferedWriter(new FileWriter(dstFile));
                try {
                    if (NotificationManagerService.DBG) {
                        VSlog.d(NotificationWhiteListManager.TAG, "createNewFile " + filePath);
                    }
                    baos.toString();
                    String content = AESUtils.aesEncryptForP(baos.toString());
                    bufferedWriter.write(content);
                    callback.onStoreFinish();
                    bufferedWriter.close();
                } finally {
                }
            } catch (Exception e3) {
                VSlog.d(NotificationWhiteListManager.TAG, "saveWhiteListToXmlFile cause exception: " + e3.fillInStackTrace());
                callback.onStoreError(e3);
            }
        }
    }
}
