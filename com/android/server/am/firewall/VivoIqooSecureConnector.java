package com.android.server.am.firewall;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoIqooSecureConnector {
    private static final String ALLOWED = "allowed";
    private static final String AUTHORITY = "com.vivo.appfilter.provider.secureprovider";
    private static final String BROADCAST_PRO = "persist.sys.appfilterbroadcast";
    private static final String CACHED_FILE_NAME = "/data/bring_up_apps.xml";
    private static final Uri CONTENT_URI = Uri.parse("content://com.vivo.appfilter.provider.secureprovider/bring_up_other_apps");
    private static final String FIELD_CALLER_PACKAGENAMES_DISABLED = "caller_package_names_disabled";
    private static final String FIELD_CALLER_PACKAGENAMES_ENABLED = "caller_package_names_enabled";
    private static final String FIELD_COMPONENT_LIST = "component_list";
    private static final String FIELD_DEFAULT_WHITE = "default_white";
    private static final String FIELD_ID = "_id";
    private static final String FIELD_PACKAGE_NAME = "package_name";
    private static final String FIELD_SYSTEM_TYPE = "system_type";
    private static final String FIELD_TYPE_LIMITS = "type_limits";
    private static final String IQOOSECURE_CALLBACK_SERVICE = "com.vivo.appfilter.service.VivoBringupManagerService";
    private static final String IQOOSECURE_PACKAGENAME = "com.vivo.appfilter";
    private static final String JUMP_PROMPT_SEC_INFOBROADCAST_ACTION = "com.vivo.appfilter.jumpprompt.secinfo";
    private static final int MSG_GET_DEFAULT_IME = 5;
    private static final int MSG_READ_FROM_FILE = 1;
    private static final int MSG_UPDATE_CACHE_LIST = 3;
    private static final int MSG_UPDATE_SYSTEM_LIST = 4;
    private static final int MSG_WRITE_TO_FILE = 2;
    private static final String TABLET_NAME = "/bring_up_other_apps";
    private ContentObserver mContentObserver;
    private final Context mContext;
    private String mCurMethodPackage;
    private Handler mHandler;
    private String mJumpPrompOAID;
    private String mJumpPromptUnencryptedKey;
    private ContentResolver mResolver;
    private SecureConnectorReceiver mSecureConnectorReceiver;
    private ContentObserver mSystemContentObserver;
    private String TAG = VivoFirewall.TAG;
    private boolean mEnable = false;
    private boolean mHaveRegisterOberver = false;
    private boolean mOnlyScreenOff = false;
    private boolean mScreenOff = false;
    private boolean mActivityScreenOffSwitch = false;
    private boolean mStartInstrumentSwitch = false;
    private boolean mAppJumpPromptSwitch = false;
    private boolean mJumpDeepLinkControlSwitch = false;
    private boolean mAllProviderType = false;
    private boolean mAllActivityType = false;
    private boolean mCallerNullTypeSwitch = false;
    private int mBringupContinuousSwitch = 0;
    private int mMaxComboTimes = 8;
    private int mMaxComboDuration = 1000;
    private int mRemoteAppJumpPromptPolicy = -1;
    private File mFileName = new File(CACHED_FILE_NAME);
    private HashMap<String, VivoAppRuleItem> mWhiteStartupMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mActivityComponentMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mFgActivityCtrlMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mFgActivityWhiteMap = new HashMap<>();
    private ArrayList<String> mSystemAppBlackList = new ArrayList<>();
    private ArrayList<String> mSpecailList = new ArrayList<>();
    private ArrayList<String> mSysTypeList = new ArrayList<>();
    private ArrayList<String> mSyncForbidTypeList = new ArrayList<>();
    private HashMap<String, VivoSpecialRuleItem> mAppJumpCallerWhiteMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mAppJumpCallerBlackMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mAppJumpCalledWhiteMap = new HashMap<>();
    private HashMap<String, VivoSpecialRuleItem> mAppJumpCalledBlackMap = new HashMap<>();
    private HashSet<String> mPlatformApps = new HashSet<>();
    private String BROADCAST_SWITCH = "com.vivo.appfilter.BringUpSwitch";
    private VivoCacheFileMgr mVivoCacheFileRW = new VivoCacheFileMgr();
    private IntentFilter mIntentFilter = new IntentFilter();

    public String getJumpPrompOAID() {
        return this.mJumpPrompOAID;
    }

    public String getJumpPromptUnencryptedKey() {
        if (TextUtils.isEmpty(this.mJumpPromptUnencryptedKey)) {
            log("mJumpPromptUnencryptedKey is null, request for update initiated");
            notifySCUpdateKey();
        }
        return this.mJumpPromptUnencryptedKey;
    }

    public void notifySCUpdateKey() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.am.firewall.VivoIqooSecureConnector$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifySCUpdateKey$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: requestSecretUpdate, reason: merged with bridge method [inline-methods] */
    public void lambda$notifySCUpdateKey$0() {
        try {
            Bundle bundle = this.mContext.getContentResolver().call(Uri.parse("content://com.vivo.safecenter.provider.secureprovider"), "requestSecretUpdate", (String) null, (Bundle) null);
            if (bundle != null) {
                this.mJumpPromptUnencryptedKey = bundle.getString("cert", "");
                this.mJumpPrompOAID = bundle.getString("oaid", "");
            }
        } catch (Exception e) {
        }
    }

    class SecureConnectorReceiver extends BroadcastReceiver {
        SecureConnectorReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            VivoIqooSecureConnector.this.log("firewall receive " + intent.getAction());
            if (!VivoIqooSecureConnector.this.BROADCAST_SWITCH.equals(intent.getAction())) {
                if ("android.intent.action.SCREEN_ON".equals(intent.getAction())) {
                    VivoIqooSecureConnector.this.mScreenOff = false;
                    return;
                }
                if ("android.intent.action.SCREEN_OFF".equals(intent.getAction())) {
                    VivoIqooSecureConnector.this.mScreenOff = true;
                    return;
                }
                if ("android.intent.action.USER_SWITCHED".equals(intent.getAction())) {
                    VivoIqooSecureConnector.this.mHandler.obtainMessage(3).sendToTarget();
                    VivoIqooSecureConnector.this.mHandler.obtainMessage(5).sendToTarget();
                    return;
                }
                if ("android.intent.action.PACKAGE_ADDED".equals(intent.getAction())) {
                    Uri data = intent.getData();
                    if (data != null) {
                        VivoIqooSecureConnector.this.checkPlatformApp(data.getSchemeSpecificPart());
                        return;
                    }
                    return;
                }
                if (VivoIqooSecureConnector.JUMP_PROMPT_SEC_INFOBROADCAST_ACTION.equals(intent.getAction())) {
                    VivoIqooSecureConnector.this.mJumpPromptUnencryptedKey = intent.getStringExtra("secinfo");
                    VivoIqooSecureConnector.this.mJumpPrompOAID = intent.getStringExtra("oaid");
                    return;
                }
                return;
            }
            boolean fromAppfilter = SystemProperties.getBoolean(VivoIqooSecureConnector.BROADCAST_PRO, false);
            VSlog.d(VivoIqooSecureConnector.this.TAG, "fromAppfilter:" + fromAppfilter);
            if (fromAppfilter) {
                try {
                    SystemProperties.set(VivoIqooSecureConnector.BROADCAST_PRO, SystemAutoRecoverService.VALUE_SWITCH_OFF);
                } catch (RuntimeException e) {
                    e.printStackTrace();
                    VSlog.w(VivoIqooSecureConnector.this.TAG, "Throw runtime exception while setting prop");
                }
                boolean switchOn = intent.getBooleanExtra("switchon", false);
                boolean onlyScreenOff = intent.getBooleanExtra("onlyScreenOff", false);
                VivoIqooSecureConnector.this.mMaxComboTimes = intent.getIntExtra("maxComboTimes", 8);
                VivoIqooSecureConnector.this.mMaxComboDuration = intent.getIntExtra("maxComboDuration", 1000);
                VivoIqooSecureConnector.this.mOnlyScreenOff = onlyScreenOff;
                VivoIqooSecureConnector.this.mAllProviderType = intent.getBooleanExtra("allProviderType", false);
                VivoIqooSecureConnector.this.mAllActivityType = intent.getBooleanExtra("allActivityType", false);
                VivoIqooSecureConnector.this.mCallerNullTypeSwitch = intent.getBooleanExtra("callerNullTypeSwitch", false);
                VivoIqooSecureConnector.this.mBringupContinuousSwitch = intent.getIntExtra("bringupContinuousSwitch", 0);
                VivoIqooSecureConnector.this.mActivityScreenOffSwitch = intent.getBooleanExtra("activityScreenOffSwitch", false);
                VivoIqooSecureConnector.this.mStartInstrumentSwitch = intent.getBooleanExtra("startInstrumentSwitch", false);
                VivoIqooSecureConnector.this.mAppJumpPromptSwitch = intent.getBooleanExtra("appJumpPromptSwitch", true);
                VivoIqooSecureConnector.this.mRemoteAppJumpPromptPolicy = intent.getIntExtra("appRemoteJumpPromptPolicy", -1);
                VivoIqooSecureConnector.this.mJumpDeepLinkControlSwitch = intent.getBooleanExtra("jumpDeepLinkControlSwitch", true);
                if (!VivoIqooSecureConnector.this.mJumpDeepLinkControlSwitch) {
                    SystemProperties.set(VivoFirewall.VFW_VERSION, "6");
                }
                if (VivoIqooSecureConnector.this.mSysTypeList == null) {
                    VivoIqooSecureConnector.this.mSysTypeList = new ArrayList();
                }
                if (VivoIqooSecureConnector.this.mSysTypeList != null) {
                    VivoIqooSecureConnector.this.mSysTypeList.clear();
                }
                VivoIqooSecureConnector.this.mSysTypeList.addAll(intent.getStringArrayListExtra("sysTypeList"));
                if (VivoIqooSecureConnector.this.mSyncForbidTypeList == null) {
                    VivoIqooSecureConnector.this.mSyncForbidTypeList = new ArrayList();
                }
                if (VivoIqooSecureConnector.this.mSyncForbidTypeList != null) {
                    VivoIqooSecureConnector.this.mSyncForbidTypeList.clear();
                }
                VivoIqooSecureConnector.this.mSyncForbidTypeList.addAll(intent.getStringArrayListExtra("syncForbidTypeList"));
                VivoIqooSecureConnector.this.log("firewall receive switch broadcast switchon = " + switchOn + ", onlyScreenOff = " + onlyScreenOff + ",mStartInstrumentSwitch=" + VivoIqooSecureConnector.this.mStartInstrumentSwitch + ",mMaxComboTimes=" + VivoIqooSecureConnector.this.mMaxComboTimes + ",mMaxComboDuration=" + VivoIqooSecureConnector.this.mMaxComboDuration + ",mSyncForbidTypeList=" + VivoIqooSecureConnector.this.mSyncForbidTypeList + ",mSysTypeList=" + VivoIqooSecureConnector.this.mSysTypeList + ",mRemoteAppJumpPromptPolicy" + VivoIqooSecureConnector.this.mRemoteAppJumpPromptPolicy + ", mJumpDeepLinkControlSwitch" + VivoIqooSecureConnector.this.mJumpDeepLinkControlSwitch);
                if (switchOn) {
                    VivoIqooSecureConnector.this.setEnable(true);
                } else {
                    VivoIqooSecureConnector.this.setEnable(false);
                }
            }
        }
    }

    class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            synchronized (VivoIqooSecureConnector.this.mWhiteStartupMap) {
                switch (msg.what) {
                    case 1:
                        boolean fromSetEnableFunction = msg.arg1 == 1;
                        boolean result = VivoIqooSecureConnector.this.mVivoCacheFileRW.readConfigXmlFile(VivoIqooSecureConnector.this.mFileName, VivoIqooSecureConnector.this.mWhiteStartupMap);
                        if (!fromSetEnableFunction) {
                            VivoIqooSecureConnector.this.mEnable = result;
                            break;
                        }
                        break;
                    case 2:
                        VivoIqooSecureConnector.this.mVivoCacheFileRW.writeConfigXmlFile(VivoIqooSecureConnector.this.mWhiteStartupMap, VivoIqooSecureConnector.this.mFileName, VivoIqooSecureConnector.this.mEnable);
                        break;
                    case 3:
                        long id = Long.MAX_VALUE;
                        if (msg.obj != null) {
                            id = ((Long) msg.obj).longValue();
                        }
                        VivoIqooSecureConnector.this.updateCacheList(id);
                        break;
                    case 5:
                        String imeId = Settings.Secure.getStringForUser(VivoIqooSecureConnector.this.mResolver, "default_input_method", -2);
                        if (!TextUtils.isEmpty(imeId)) {
                            VivoIqooSecureConnector.this.mCurMethodPackage = imeId.split("/")[0];
                            break;
                        }
                        break;
                }
            }
        }
    }

    class IqooSecureDBObserver extends ContentObserver {
        public IqooSecureDBObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            Uri defaultImeUri = Settings.Secure.getUriFor("default_input_method");
            if (defaultImeUri.equals(uri)) {
                VivoIqooSecureConnector.this.log("IMEObserver onChange uri=" + uri);
                VivoIqooSecureConnector.this.mHandler.obtainMessage(5).sendToTarget();
                return;
            }
            Long id = null;
            try {
                id = Long.valueOf(ContentUris.parseId(uri));
            } catch (Exception e) {
            }
            if (id == null) {
                VivoIqooSecureConnector.this.mHandler.removeMessages(3);
            }
            VivoIqooSecureConnector.this.log("IqooSecureDBListener onChange uri=" + uri + ",id=" + id);
            Message msg = VivoIqooSecureConnector.this.mHandler.obtainMessage(3);
            msg.obj = id;
            VivoIqooSecureConnector.this.mHandler.sendMessageDelayed(msg, 500L);
        }
    }

    public VivoIqooSecureConnector(Context context, Looper lopper) {
        this.mHandler = null;
        this.mResolver = null;
        this.mContext = context;
        this.mHandler = new MyHandler(lopper);
        this.mResolver = this.mContext.getContentResolver();
        this.mContentObserver = new IqooSecureDBObserver(this.mHandler);
        this.mIntentFilter.addAction(this.BROADCAST_SWITCH);
        this.mIntentFilter.addAction("android.intent.action.SCREEN_OFF");
        this.mIntentFilter.addAction("android.intent.action.SCREEN_ON");
        this.mIntentFilter.addAction("android.intent.action.USER_SWITCHED");
        this.mIntentFilter.addAction(JUMP_PROMPT_SEC_INFOBROADCAST_ACTION);
        this.mSecureConnectorReceiver = new SecureConnectorReceiver();
    }

    public void registerBroadcast() {
        this.mContext.registerReceiver(this.mSecureConnectorReceiver, this.mIntentFilter, null, this.mHandler, 2);
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction("android.intent.action.PACKAGE_ADDED");
        pkgFilter.addDataScheme("package");
        this.mContext.registerReceiver(this.mSecureConnectorReceiver, pkgFilter, null, this.mHandler);
    }

    public void startObserver() {
        if (this.mHaveRegisterOberver) {
            return;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.registerContentObserver(CONTENT_URI, true, this.mContentObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor("default_input_method"), false, this.mContentObserver, -1);
        updateCacheList(Long.MAX_VALUE);
        this.mHandler.obtainMessage(5).sendToTarget();
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoIqooSecureConnector.1
            @Override // java.lang.Runnable
            public void run() {
                VivoIqooSecureConnector.this.startGetPlatformAppList();
            }
        }, 8000L);
        this.mHaveRegisterOberver = true;
    }

    public void stopObserver() {
        if (!this.mHaveRegisterOberver) {
            return;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.unregisterContentObserver(this.mContentObserver);
        this.mHaveRegisterOberver = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCacheList(long id) {
        int i;
        String callerPkgDisable;
        String callerPkgEnable;
        int i2;
        int i3;
        int i4;
        VivoSpecialRuleItem ruleItem;
        synchronized (this.mWhiteStartupMap) {
            int i5 = 0;
            int defaultwhite = 1;
            boolean totalUpdate = id == Long.MAX_VALUE;
            Cursor cursor = null;
            try {
                try {
                    cursor = totalUpdate ? this.mResolver.query(ContentProvider.maybeAddUserId(CONTENT_URI, ActivityManager.getCurrentUser()), new String[]{FIELD_PACKAGE_NAME, FIELD_CALLER_PACKAGENAMES_ENABLED, FIELD_CALLER_PACKAGENAMES_DISABLED, ALLOWED, FIELD_DEFAULT_WHITE, FIELD_SYSTEM_TYPE, FIELD_TYPE_LIMITS, FIELD_COMPONENT_LIST}, null, null, null) : this.mResolver.query(ContentProvider.maybeAddUserId(CONTENT_URI, ActivityManager.getCurrentUser()), new String[]{FIELD_PACKAGE_NAME, FIELD_CALLER_PACKAGENAMES_ENABLED, FIELD_CALLER_PACKAGENAMES_DISABLED, ALLOWED, FIELD_DEFAULT_WHITE, FIELD_SYSTEM_TYPE, FIELD_TYPE_LIMITS, FIELD_COMPONENT_LIST}, "_id = " + id, null, null);
                } catch (Exception e) {
                    VSlog.w(this.TAG, "Exception", e.fillInStackTrace());
                    if (cursor != null) {
                    }
                }
                if (cursor == null) {
                    if (cursor != null) {
                        cursor.close();
                    }
                    return;
                }
                if (this.mWhiteStartupMap != null && totalUpdate) {
                    this.mWhiteStartupMap.clear();
                }
                if (this.mWhiteStartupMap == null) {
                    this.mWhiteStartupMap = new HashMap<>();
                }
                if (this.mSpecailList != null && totalUpdate) {
                    this.mSpecailList.clear();
                }
                if (this.mSpecailList == null) {
                    this.mSpecailList = new ArrayList<>();
                }
                if (this.mSystemAppBlackList != null && totalUpdate) {
                    this.mSystemAppBlackList.clear();
                }
                if (this.mSystemAppBlackList == null) {
                    this.mSystemAppBlackList = new ArrayList<>();
                }
                if (this.mActivityComponentMap != null && totalUpdate) {
                    this.mActivityComponentMap.clear();
                }
                if (this.mFgActivityCtrlMap != null && totalUpdate) {
                    this.mFgActivityCtrlMap.clear();
                }
                if (this.mFgActivityWhiteMap != null && totalUpdate) {
                    this.mFgActivityWhiteMap.clear();
                }
                if (totalUpdate) {
                    this.mAppJumpCallerWhiteMap.clear();
                    this.mAppJumpCalledWhiteMap.clear();
                    this.mAppJumpCallerBlackMap.clear();
                    this.mAppJumpCalledBlackMap.clear();
                }
                while (cursor.moveToNext()) {
                    String pkgName = cursor.getString(i5);
                    String callerPkgEnable2 = cursor.getString(defaultwhite);
                    String callerPkgDisable2 = cursor.getString(2);
                    int allowed = cursor.getInt(3);
                    int defaultwhite2 = cursor.getInt(4);
                    int sysType = cursor.getInt(5);
                    int typeLimit = cursor.getInt(6);
                    String componentList = cursor.getString(7);
                    if (defaultwhite2 == 8) {
                        this.mSpecailList.add(pkgName);
                        i5 = 0;
                    } else if (defaultwhite2 == 9) {
                        this.mSystemAppBlackList.add(pkgName);
                        i5 = 0;
                    } else if (defaultwhite2 != 10 || TextUtils.isEmpty(callerPkgDisable2)) {
                        List<String> listAsList = null;
                        if (defaultwhite2 == 12) {
                            if (TextUtils.isEmpty(callerPkgEnable2) && TextUtils.isEmpty(callerPkgDisable2)) {
                                i = 5;
                                callerPkgDisable = callerPkgDisable2;
                                callerPkgEnable = callerPkgEnable2;
                            }
                            VivoSpecialRuleItem fgActivityRuleItem = new VivoSpecialRuleItem(defaultwhite2, pkgName, callerPkgEnable2 == null ? null : Arrays.asList(callerPkgEnable2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)), callerPkgDisable2 == null ? null : Arrays.asList(callerPkgDisable2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)), null);
                            this.mFgActivityCtrlMap.put(pkgName, fgActivityRuleItem);
                            i5 = 0;
                            defaultwhite = 1;
                        } else {
                            i = 5;
                            callerPkgDisable = callerPkgDisable2;
                            callerPkgEnable = callerPkgEnable2;
                        }
                        if (defaultwhite2 == 13) {
                            VivoSpecialRuleItem fgActivityWhiteRuleItem = new VivoSpecialRuleItem(defaultwhite2, pkgName, callerPkgEnable == null ? null : Arrays.asList(callerPkgEnable.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)), callerPkgDisable == null ? null : Arrays.asList(callerPkgDisable.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)), null);
                            this.mFgActivityWhiteMap.put(pkgName, fgActivityWhiteRuleItem);
                            i5 = 0;
                            defaultwhite = 1;
                        } else {
                            String callerPkgEnable3 = callerPkgEnable;
                            if (defaultwhite2 == 15) {
                                if (!this.mAppJumpCallerWhiteMap.containsKey(pkgName)) {
                                    this.mAppJumpCallerWhiteMap.put(pkgName, null);
                                }
                                if (this.mAppJumpCalledWhiteMap.containsKey(pkgName)) {
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else {
                                    this.mAppJumpCalledWhiteMap.put(pkgName, null);
                                    i5 = 0;
                                    defaultwhite = 1;
                                }
                            } else if (defaultwhite2 == 16) {
                                if (!this.mAppJumpCallerBlackMap.containsKey(pkgName)) {
                                    this.mAppJumpCallerBlackMap.put(pkgName, null);
                                }
                                if (this.mAppJumpCalledBlackMap.containsKey(pkgName)) {
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else {
                                    this.mAppJumpCalledBlackMap.put(pkgName, null);
                                    i5 = 0;
                                    defaultwhite = 1;
                                }
                            } else if (defaultwhite2 < 17 || defaultwhite2 > 20) {
                                VivoAppRuleItem item = this.mWhiteStartupMap.get(pkgName) == null ? new VivoAppRuleItem(pkgName) : this.mWhiteStartupMap.get(pkgName);
                                if (defaultwhite2 == 0 || defaultwhite2 == i) {
                                    item.setAllowBringup(allowed != 0);
                                    item.setSystemType(sysType);
                                } else {
                                    item.setRuleType(defaultwhite2, true);
                                    item.setTypeLimit(defaultwhite2, typeLimit);
                                }
                                if (!TextUtils.isEmpty(callerPkgEnable3)) {
                                    for (String str : callerPkgEnable3.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                                        if (defaultwhite2 == 2 || defaultwhite2 == 4) {
                                            item.addToTypeList(defaultwhite2, str);
                                        }
                                    }
                                }
                                if (TextUtils.isEmpty(callerPkgDisable)) {
                                    i2 = 1;
                                } else {
                                    for (String str2 : callerPkgDisable.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                                        if (defaultwhite2 == 1 || defaultwhite2 == 3) {
                                            item.addToTypeList(defaultwhite2, str2);
                                        }
                                    }
                                    i2 = 1;
                                }
                                if (!TextUtils.isEmpty(componentList)) {
                                    String[] strArray = componentList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                                    for (String str3 : strArray) {
                                        item.addToComponentList(defaultwhite2, str3);
                                    }
                                }
                                this.mWhiteStartupMap.put(pkgName, item);
                                defaultwhite = i2;
                                i5 = 0;
                            } else {
                                log("appStartJump config info type:" + defaultwhite2 + ", name:" + defaultwhite2 + ", pkgEnable:" + callerPkgEnable3 + ", pkgDisable:" + callerPkgDisable);
                                List<String> fgEnableList = callerPkgEnable3 == null ? null : Arrays.asList(callerPkgEnable3.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                                if (callerPkgDisable != null) {
                                    listAsList = Arrays.asList(callerPkgDisable.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                                }
                                List<String> fgDisableList = listAsList;
                                if (fgEnableList == null && fgDisableList == null) {
                                    i3 = 20;
                                    i4 = 17;
                                    ruleItem = null;
                                } else {
                                    i3 = 20;
                                    i4 = 17;
                                    VivoSpecialRuleItem ruleItem2 = new VivoSpecialRuleItem(defaultwhite2, pkgName, fgEnableList, fgDisableList, null);
                                    ruleItem = ruleItem2;
                                }
                                if (defaultwhite2 == i4) {
                                    this.mAppJumpCallerWhiteMap.put(pkgName, ruleItem);
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else if (defaultwhite2 == 18) {
                                    this.mAppJumpCalledWhiteMap.put(pkgName, ruleItem);
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else if (defaultwhite2 == 19) {
                                    this.mAppJumpCallerBlackMap.put(pkgName, ruleItem);
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else if (defaultwhite2 == i3) {
                                    this.mAppJumpCalledBlackMap.put(pkgName, ruleItem);
                                    i5 = 0;
                                    defaultwhite = 1;
                                } else {
                                    i5 = 0;
                                    defaultwhite = 1;
                                }
                            }
                        }
                    } else {
                        List<String> compList = componentList != null ? Arrays.asList(componentList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) : null;
                        VivoSpecialRuleItem componentRuleItem = new VivoSpecialRuleItem(defaultwhite2, pkgName, null, Arrays.asList(callerPkgDisable2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)), compList);
                        this.mActivityComponentMap.put(pkgName, componentRuleItem);
                        i5 = 0;
                        defaultwhite = 1;
                    }
                }
                if (cursor != null) {
                    cursor.close();
                }
            } catch (Throwable th) {
                if (cursor != null) {
                    cursor.close();
                }
                throw th;
            }
        }
    }

    public HashMap<String, VivoAppRuleItem> getWhiteStartupData() {
        return this.mWhiteStartupMap;
    }

    public ArrayList<String> getSpecialStartupData() {
        return this.mSpecailList;
    }

    public ArrayList<String> getSytemAppBlackList() {
        return this.mSystemAppBlackList;
    }

    public HashMap<String, VivoSpecialRuleItem> getActivityComponentMap() {
        return this.mActivityComponentMap;
    }

    public HashMap<String, VivoSpecialRuleItem> getFgActivityCtrlMap() {
        return this.mFgActivityCtrlMap;
    }

    public HashMap<String, VivoSpecialRuleItem> getFgActivityWhiteMap() {
        return this.mFgActivityWhiteMap;
    }

    public int getMaxComboTimes() {
        return this.mMaxComboTimes;
    }

    public int getMaxComboDuration() {
        return this.mMaxComboDuration;
    }

    public boolean isEnable() {
        return this.mEnable;
    }

    public boolean isInRightScreenState() {
        return !this.mOnlyScreenOff || this.mScreenOff;
    }

    public boolean getActivityScreenSwitch() {
        return this.mActivityScreenOffSwitch;
    }

    public boolean getStartInstrumentSwitch() {
        return this.mStartInstrumentSwitch;
    }

    public boolean getAppJumpPromptSwitch() {
        return this.mAppJumpPromptSwitch;
    }

    public boolean getJumpDeepLinkControlSwitch() {
        return this.mJumpDeepLinkControlSwitch;
    }

    public int getRemoteAppJumpPromptPolicy() {
        return this.mRemoteAppJumpPromptPolicy;
    }

    public boolean checkDefaultIMEPackage(String packageName) {
        if (TextUtils.isEmpty(this.mCurMethodPackage)) {
            this.mHandler.obtainMessage(5).sendToTarget();
        }
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        log("checkDefaultIMEPackage mCurMethodPackage=" + this.mCurMethodPackage);
        return packageName.equals(this.mCurMethodPackage);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean setEnable(boolean enable) {
        synchronized (this.mWhiteStartupMap) {
            Message msg = Message.obtain();
            msg.arg1 = 1;
            if (enable) {
                startObserver();
            } else {
                stopObserver();
            }
            this.mEnable = enable;
        }
        return enable;
    }

    public void bringupIqooService(Message msg) {
        Intent intent = new Intent(IQOOSECURE_CALLBACK_SERVICE);
        intent.setPackage("com.vivo.appfilter");
        intent.putExtras(msg.getData());
        try {
            log("Firewall: START IQOOSECURE_CALLBACK_SERVICE");
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            if (VivoFirewall.DEBUG) {
                VSlog.d(this.TAG, "Firewall: START IQOOSECURE SERVICE Failed");
            }
        }
    }

    public boolean isSysTypeOn(String sysType) {
        if (sysType == null || this.mSysTypeList == null || this.mSysTypeList.size() == 0) {
            return false;
        }
        return this.mSysTypeList.contains(sysType);
    }

    public boolean isForbiddenSyncType(String syncType) throws NumberFormatException {
        if (syncType == null || this.mSyncForbidTypeList == null || this.mSyncForbidTypeList.size() == 0) {
            return false;
        }
        if (this.mSyncForbidTypeList.contains(syncType)) {
            return true;
        }
        if (this.mSyncForbidTypeList.contains("vivoUid")) {
            try {
                int uid = Integer.parseInt(syncType);
                if (uid >= 10000 && uid <= 19999) {
                    return true;
                }
            } catch (Exception e) {
                VSlog.d(this.TAG, "sync reason is not uid");
            }
        }
        return false;
    }

    public boolean isSystemAppControled(String packageName) {
        if (this.mSystemAppBlackList.size() == 0 || TextUtils.isEmpty(packageName) || !this.mSystemAppBlackList.contains(packageName)) {
            return false;
        }
        VSlog.d(this.TAG, packageName + " is under controled!");
        return true;
    }

    public boolean isAppJumpPromptWhiteList(String callerPkg, String calledPkg) {
        VivoSpecialRuleItem item;
        if (this.mAppJumpCallerWhiteMap.containsKey(callerPkg) && ((item = this.mAppJumpCallerWhiteMap.get(callerPkg)) == null || item.isBlackListEmpty() || !item.isBlackListContains(calledPkg))) {
            return true;
        }
        if (this.mAppJumpCalledWhiteMap.containsKey(calledPkg)) {
            VivoSpecialRuleItem item2 = this.mAppJumpCalledWhiteMap.get(calledPkg);
            return item2 == null || item2.isBlackListEmpty() || !item2.isBlackListContains(callerPkg);
        }
        return false;
    }

    public boolean isAppJumpPromptBlackList(String callerPkg, String calledPkg) {
        VivoSpecialRuleItem item;
        VivoSpecialRuleItem item2;
        if (isAppJumpPromptWhiteList(callerPkg, calledPkg)) {
            return false;
        }
        if (this.mAppJumpCallerBlackMap.containsKey(callerPkg) && ((item2 = this.mAppJumpCallerBlackMap.get(callerPkg)) == null || item2.isWhiteListEmpty() || !item2.isWhiteListContains(calledPkg))) {
            return true;
        }
        return this.mAppJumpCalledBlackMap.containsKey(calledPkg) && ((item = this.mAppJumpCalledBlackMap.get(calledPkg)) == null || item.isWhiteListEmpty() || !item.isWhiteListContains(callerPkg));
    }

    public boolean checkActivityComponentState(String callerPackage, String topComponent, String bingupComponent) {
        VivoSpecialRuleItem componentRuleItem = this.mActivityComponentMap.get(bingupComponent);
        if (componentRuleItem == null || !componentRuleItem.checkActivityComponentState(callerPackage, topComponent)) {
            VivoSpecialRuleItem componentRuleItem2 = this.mActivityComponentMap.get("*/" + bingupComponent.split("/")[1]);
            if (componentRuleItem2 != null && componentRuleItem2.checkActivityComponentState(callerPackage, topComponent)) {
                return true;
            }
            return false;
        }
        return true;
    }

    public boolean isPlatformApp(String pkgName) {
        return this.mPlatformApps.contains(pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startGetPlatformAppList() {
        try {
            List<PackageInfo> allAppsList = this.mContext.getPackageManager().getInstalledPackages(0);
            for (PackageInfo info : allAppsList) {
                if ((info.applicationInfo.flags & 129) != 0 || this.mContext.getPackageManager().checkSignatures(VivoPermissionUtils.OS_PKG, info.packageName) == 0) {
                    this.mPlatformApps.add(info.packageName);
                }
            }
        } catch (Exception e) {
            log("get platform app list e " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkPlatformApp(String pkgName) {
        try {
            if (this.mContext.getPackageManager().checkSignatures(VivoPermissionUtils.OS_PKG, pkgName) == 0) {
                this.mPlatformApps.add(pkgName);
            }
        } catch (Exception e) {
            log("check platform app e " + e);
        }
    }

    public boolean isAllProviderTypeOn() {
        return this.mAllProviderType;
    }

    public boolean isAllActivityTypeOn() {
        return this.mAllActivityType;
    }

    public boolean isCallerNullTypeOn() {
        return this.mCallerNullTypeSwitch;
    }

    public int getBringupContinuousSwitch() {
        return this.mBringupContinuousSwitch;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String info) {
        VSlog.d(this.TAG, info);
    }

    public void dumpCachedInfo(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        if (args.length <= 1) {
            if (pw != null) {
                pw.println("Invalid argument!");
            }
        } else {
            String type = args[opti];
            if ("print".equals(type)) {
                dumpPrint(fd, pw, args, opti);
            } else {
                pw.println("Invalid argument!");
            }
        }
    }

    private void dumpPrint(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        pw.println("enable: " + this.mEnable);
        pw.println("providerType: " + this.mAllProviderType);
        pw.println("activityType: " + this.mAllActivityType);
        pw.println("activityScreenOffSwitch: " + this.mActivityScreenOffSwitch);
        pw.println("startInstrumentSwitch: " + this.mStartInstrumentSwitch);
        pw.println("callerNullType: " + this.mCallerNullTypeSwitch);
        pw.println("bringupContinuousSwitch: " + this.mBringupContinuousSwitch);
        if (this.mWhiteStartupMap != null) {
            for (Map.Entry<String, VivoAppRuleItem> entry : this.mWhiteStartupMap.entrySet()) {
                VivoAppRuleItem item = entry.getValue();
                pw.println("----------------------");
                item.dump(pw);
                pw.println("----------------------");
            }
        }
        if (this.mSyncForbidTypeList != null && this.mSyncForbidTypeList.size() > 0) {
            Iterator<String> it = this.mSyncForbidTypeList.iterator();
            while (it.hasNext()) {
                String syncType = it.next();
                pw.println("Forbid sync type:" + syncType);
            }
        }
        if (this.mSysTypeList != null && this.mSysTypeList.size() > 0) {
            Iterator<String> it2 = this.mSysTypeList.iterator();
            while (it2.hasNext()) {
                String sysType = it2.next();
                pw.println("sys type:" + sysType);
            }
        }
    }

    private void dumpPolicy(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        if (args != null && args.length == 3 && "policy".equals(args[1])) {
            if ("true".equals(args[2])) {
                pw.println("turn on bringup function.");
                setEnable(true);
            } else {
                pw.println("turn off bringup function.");
                setEnable(false);
            }
        }
    }

    private void dumpRead(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        this.mHandler.removeMessages(1);
        this.mHandler.sendEmptyMessage(1);
    }

    private void dumpWrite(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        this.mHandler.removeMessages(2);
        this.mHandler.sendEmptyMessage(2);
    }

    private void dumpChange(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        if (args.length <= 2) {
            if (pw != null) {
                pw.println("  Invalid argument!");
                return;
            }
            return;
        }
        if (args.length == 4 && !TextUtils.isEmpty(args[2]) && !TextUtils.isEmpty(args[3])) {
            if (this.mWhiteStartupMap.get(args[2]) != null) {
                if ("true".equals(args[3])) {
                    this.mWhiteStartupMap.get(args[2]).setAllowBringup(true);
                } else {
                    this.mWhiteStartupMap.get(args[2]).setAllowBringup(false);
                }
            } else {
                VivoAppRuleItem item = new VivoAppRuleItem(args[2]);
                if ("true".equals(args[3])) {
                    item.setAllowBringup(true);
                } else {
                    item.setAllowBringup(false);
                }
                this.mWhiteStartupMap.put(args[2], item);
            }
        }
        if (args.length == 5 && !TextUtils.isEmpty(args[2]) && !TextUtils.isEmpty(args[3]) && !TextUtils.isEmpty(args[4])) {
            if ("true".equals(args[4])) {
                if (this.mWhiteStartupMap.get(args[2]) != null) {
                    this.mWhiteStartupMap.get(args[2]).getBringupRule().put(args[3], true);
                    return;
                }
                VivoAppRuleItem item2 = new VivoAppRuleItem(args[2]);
                item2.getBringupRule().put(args[3], true);
                this.mWhiteStartupMap.put(args[2], item2);
                return;
            }
            if (this.mWhiteStartupMap.get(args[2]) != null) {
                this.mWhiteStartupMap.get(args[2]).getBringupRule().put(args[3], false);
                return;
            }
            VivoAppRuleItem item3 = new VivoAppRuleItem(args[2]);
            item3.getBringupRule().put(args[3], false);
            this.mWhiteStartupMap.put(args[2], item3);
        }
    }
}
