package com.vivo.services.adaptiveui;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.os.Binder;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtFeature;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.VivoFrameworkFactory;
import vivo.app.adaptiveui.manager.ActivityConfig;
import vivo.app.adaptiveui.manager.AdaptiveDeviceInfo;
import vivo.app.adaptiveui.manager.AdaptiveViewStrategy;
import vivo.app.adaptiveui.manager.AppConfig;
import vivo.app.adaptiveui.manager.IAdaptiveCallback;
import vivo.app.adaptiveui.manager.IAdaptiveUiService;
import vivo.app.adaptiveui.utils.AdaptiveConstant;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.RawFileContent;

/* loaded from: classes.dex */
public class AdaptiveUiService extends IAdaptiveUiService.Stub {
    private static final String ADAPTIVE_CONFIG_EXECUTED = "T";
    private static final String ADAPTIVE_CONFIG_NOT_EXECUTED = "F";
    private static final String ADAPTIVE_EVENT_KEY = "strategy";
    private static final String ADAPTIVE_ONLINE_DIR = "bbkcore";
    private static final String INTENT_ADAPTIVE_UI_LIST_CHANGED = "vivo.intent.action.ADAPTIVE_UI_LIST_CHANGED";
    private static final String PACKAGE_ADAPTIVEUI_PLUGIN = "vivo.app.adaptiveui.plugin";
    private static final String PKG_VERSION_NAME = "com.vivo.adaptiveui";
    private static final String SETTINGS_ADAPTIVE_CONFIG_VERSION = "adaptive_ui_config_version_code";
    private static final String SETTINGS_APP_CRASH_LIST = "adaptive_ui_app_crash_list";
    private static final String SETTINGS_DISABLED_LIST = "adaptive_ui_disabled_list";
    private static final String SETTINGS_NEW_APP_LIST = "adaptive_ui_new_app_list";
    private static final String TAG = "AdaptiveUI_Service";
    private static final String TAG_ADAPTIVE_ACTIVITY = "a";
    private static final String TAG_ADAPTIVE_ACTIVITY_CONFIG = "ac";
    private static final String TAG_ADAPTIVE_CONFIG = "c";
    private static final String TAG_ADAPTIVE_CUSTOM_PARAM = "cp";
    private static final String TAG_ADAPTIVE_DENSITY = "d";
    private static final String TAG_ADAPTIVE_ENABLE = "enable";
    private static final String TAG_ADAPTIVE_ENABLE_CONFIG = "ec";
    private static final String TAG_ADAPTIVE_ENABLE_METRICS = "em";
    private static final String TAG_ADAPTIVE_ENABLE_METRICS_WIDTH = "emw";
    private static final String TAG_ADAPTIVE_ENABLE_TABLET_LAND = "etl";
    private static final String TAG_ADAPTIVE_ENABLE_WEBVIEW = "ew";
    private static final String TAG_ADAPTIVE_GROUP = "group";
    private static final String TAG_ADAPTIVE_MAX_VERSION_NAME = "mavn";
    private static final String TAG_ADAPTIVE_MAX_WEB_VERSION_NAME = "mawvn";
    private static final String TAG_ADAPTIVE_METRICS_WIDTH_PIXEL = "mwp";
    private static final String TAG_ADAPTIVE_MIN_VERSION_NAME = "mivn";
    private static final String TAG_ADAPTIVE_MIN_WEB_VERSION_NAME = "miwvn";
    private static final String TAG_ADAPTIVE_OPTIONAL = "o";
    private static final String TAG_ADAPTIVE_PACKAGE = "pk";
    private static final String TAG_ADAPTIVE_PARAM = "p";
    private static final String TAG_ADAPTIVE_PRIORITY_DISABLE = "pdis";
    private static final String TAG_ADAPTIVE_SCENE = "s";
    private static final String TAG_ADAPTIVE_SCREEN_WIDTH_DP = "swp";
    private static final String TAG_ADAPTIVE_STRATEGY = "g";
    private static final String TAG_ADAPTIVE_TIME = "m";
    private static final String TAG_ADAPTIVE_TYPE = "t";
    private static final String TAG_ADAPTIVE_VERSION = "version";
    private static final String TAG_ADAPTIVE_VIEW = "v";
    private static final int VERSION_EQUAL = 0;
    private static final int VERSION_LARGER = 1;
    private static final int VERSION_SMALLER = -1;
    private static final String VIEW_CONFIG_DEBUG_FILE = "adaptive_view_config_1.0.json";
    private static final String VIEW_CONFIG_ONLINE_FILE = "adaptive_view_config_1.0.xml";
    private static final String VIEW_CONFIG_PLUGIN_FILE_FLIP = "adaptive_view_config_flip.json";
    private static final String VIEW_CONFIG_PLUGIN_FILE_FOLD = "adaptive_view_config_fold.json";
    private static final String VIEW_CONFIG_PLUGIN_FILE_PAD = "adaptive_view_config_pad.json";
    private static final String VIEW_CONFIG_PLUGIN_FILE_PHONE = "adaptive_view_config_phone.json";
    private static final String WEBVIEW_EVALUATE_ONLINE = "data/bbkcore/adaptive_webview_evaluate_1.0.xml";
    private static final String WEBVIEW_EVALUATE_PLUGIN = "adaptive_webview_evaluate_1.0.js";
    private Context mContext;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private PackageManager mPackageManager;
    private static boolean DEBUG_ADAPTIVE_UI_SERVICE = SystemProperties.getBoolean("debug.adaptiveui.service", false);
    private static final boolean FEATURE_SUPPORT = FtFeature.isFeatureSupport("vivo.software.adaptiveui");
    private static final List<String> TARGET_EXCEPTION_LIST = new ArrayList<String>() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService.1
        {
            add("Provided int[]'s size must be more than or equal to span count");
        }
    };
    private float mDeviceWidthRatio = 1.0f;
    private float mDeviceHeightRatio = 1.0f;
    private final RemoteCallbackList<IAdaptiveCallback> mAdaptiveCallback = new RemoteCallbackList<>();
    private final Object mAdaptiveCallbackLock = new Object();
    private AbsConfigurationManager mConfigurationManager = null;
    private ArrayMap<String, AppConfig> mAppConfigMap = new ArrayMap<>();
    private final ArrayMap<String, AppConfig> mOnlineConfigMap = new ArrayMap<>();
    private final ArrayMap<String, AppConfig> mSystemConfigMap = new ArrayMap<>();
    private final ArrayMap<String, Boolean> mSettingsMap = new ArrayMap<>();
    private final ArrayList<String> mDisabledList = new ArrayList<>();
    private final ArrayList<String> mInstalledPkgList = new ArrayList<>();
    private final ArrayList<String> mNewAppList = new ArrayList<>();
    private final ArrayMap<String, AppCrashInfo> mAppCrashMap = new ArrayMap<>();
    private final HashSet<String> mExceptionSet = new HashSet<>();
    private String mDisabledListString = null;
    private String mAppCrashListString = null;
    private String mNewAppListString = null;
    private final Object mAppConfigMapLock = new Object();
    private final Object mOnlineConfigMapLock = new Object();
    private final Object mSystemConfigMapLock = new Object();
    private final Object mSettingsMapLock = new Object();
    private final Object mDisabledListLock = new Object();
    private final Object mAppCrashMapLock = new Object();
    private final Object mExceptionSetLock = new Object();
    private final Object mNewAppListLock = new Object();
    private int mCurSystemUid = 0;
    private RawFileContent mWebViewEvaluateContent = null;
    private String mWebViewEvaluateString = null;
    private String mPluginFile = null;
    private RawFileContent mConfigRawFileContent = null;
    private String mConfigFileContent = null;
    private ScheduledExecutorService mExecutor = null;
    private float mOnlineConfigVersion = 0.0f;
    private float mSystemConfigVersion = 0.0f;
    private float mCurrentConfigVersion = 0.0f;
    private String mPluginPath = null;
    private final ConfigurationObserver mConfigFileObserver = new AnonymousClass2();
    private final ConfigurationObserver mWebViewEvaluateContentObserver = new AnonymousClass3();

    public AdaptiveUiService(Context context) {
        this.mContext = null;
        this.mHandlerThread = null;
        this.mHandler = null;
        this.mPackageManager = null;
        try {
            this.mContext = context;
            this.mPackageManager = this.mContext != null ? this.mContext.getPackageManager() : null;
            this.mHandlerThread = new HandlerThread(TAG);
            this.mHandlerThread.start();
            this.mHandler = new AdaptiveUiHandler(this.mHandlerThread.getLooper());
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws JSONException, NumberFormatException, IOException {
                    this.f$0.lambda$new$0();
                }
            });
        } catch (Exception e) {
            printService("AdaptiveUiService error, " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() throws JSONException, NumberFormatException, IOException {
        if (FEATURE_SUPPORT) {
            initSystemUid();
            initDeviceInfo();
            initAdaptiveConfig();
        }
    }

    private static final class AdaptiveUiHandler extends Handler {
        public AdaptiveUiHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
        }
    }

    private void initAdaptiveConfig() throws JSONException, IOException, NumberFormatException {
        initConfigManager();
        initInstalledPkgList();
        readDisabledList();
        readAppCrashList();
        readNewAppList();
        readConfigFileFromOnline();
        readConfigFileFromPlugin();
        updateVersionAndConfigInfo();
        readWebViewEvaluateFromOnline();
        readWebViewEvaluateFromPlugin();
        resetSettingsMap();
        getDisplayedAdaptiveMap();
        registerPkgChangeReceiver();
        registerTimeChangeReceiver();
    }

    private void initSystemUid() {
        this.mCurSystemUid = getCurrentSystemUser();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.USER_SWITCHED");
        this.mContext.registerReceiver(new UserSwitchedReceiver(), filter);
    }

    private boolean isCallbackRegistered(IAdaptiveCallback callback) {
        synchronized (this.mAdaptiveCallbackLock) {
            int i = this.mAdaptiveCallback.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    IAdaptiveCallback listener = this.mAdaptiveCallback.getBroadcastItem(i2);
                    if (listener != null && callback.asBinder() == listener.asBinder()) {
                        this.mAdaptiveCallback.finishBroadcast();
                        return true;
                    }
                    i = i2;
                } else {
                    this.mAdaptiveCallback.finishBroadcast();
                    return false;
                }
            }
        }
    }

    public boolean registerAdaptiveChangedListener(IAdaptiveCallback callback) {
        boolean zRegister;
        if (callback == null || isCallbackRegistered(callback)) {
            return false;
        }
        synchronized (this.mAdaptiveCallbackLock) {
            zRegister = this.mAdaptiveCallback.register(callback);
        }
        return zRegister;
    }

    public boolean unregisterAdaptiveChangedListener(IAdaptiveCallback callback) {
        boolean zUnregister;
        if (callback == null) {
            return false;
        }
        synchronized (this.mAdaptiveCallbackLock) {
            zUnregister = this.mAdaptiveCallback.unregister(callback);
        }
        return zUnregister;
    }

    private void notifyAdaptiveChanged(int mode) {
        synchronized (this.mAdaptiveCallbackLock) {
            int i = this.mAdaptiveCallback.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    IAdaptiveCallback callback = this.mAdaptiveCallback.getBroadcastItem(i2);
                    if (callback != null) {
                        try {
                            callback.onAdaptiveModeChanged(mode);
                            debugService("notifyAdaptiveChanged,  mode=" + mode);
                        } catch (Exception e) {
                            printService("notifyAdaptiveChanged error, " + e);
                        }
                    }
                    i = i2;
                } else {
                    this.mAdaptiveCallback.finishBroadcast();
                }
            }
        }
    }

    private int getCurrentSystemUser() {
        try {
            return ActivityManager.getCurrentUser();
        } catch (Exception e) {
            printService("getCurrentSystemUser error, " + e);
            return 0;
        }
    }

    private final class UserSwitchedReceiver extends BroadcastReceiver {
        private UserSwitchedReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            int currentId = intent.getIntExtra("android.intent.extra.user_handle", 0);
            int currentId2 = currentId != 999 ? currentId : 0;
            if (AdaptiveUiService.this.mCurSystemUid != currentId2) {
                AdaptiveUiService.this.mCurSystemUid = currentId2;
                AdaptiveUiService.this.readDisabledList();
                AdaptiveUiService.this.readAppCrashList();
                AdaptiveUiService.this.readNewAppList();
                AdaptiveUiService.this.updateSettingsState();
            }
            AdaptiveUiService.debugService("user switch to " + AdaptiveUiService.this.mCurSystemUid);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0038  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void initDeviceInfo() throws java.lang.NumberFormatException {
        /*
            r2 = this;
            java.lang.String r0 = android.util.FtDeviceInfo.getDeviceType()
            int r1 = r0.hashCode()
            switch(r1) {
                case -881377690: goto L2d;
                case 3145837: goto L22;
                case 106642798: goto L17;
                case 293976283: goto Lc;
                default: goto Lb;
            }
        Lb:
            goto L38
        Lc:
            java.lang.String r1 = "foldable"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto Lb
            r1 = 1
            goto L39
        L17:
            java.lang.String r1 = "phone"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto Lb
            r1 = 0
            goto L39
        L22:
            java.lang.String r1 = "flip"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto Lb
            r1 = 3
            goto L39
        L2d:
            java.lang.String r1 = "tablet"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto Lb
            r1 = 2
            goto L39
        L38:
            r1 = -1
        L39:
            switch(r1) {
                case 0: goto L4f;
                case 1: goto L47;
                case 2: goto L42;
                case 3: goto L3d;
                default: goto L3c;
            }
        L3c:
            goto L54
        L3d:
            java.lang.String r1 = "adaptive_view_config_flip.json"
            r2.mPluginFile = r1
            goto L54
        L42:
            java.lang.String r1 = "adaptive_view_config_pad.json"
            r2.mPluginFile = r1
            goto L54
        L47:
            java.lang.String r1 = "adaptive_view_config_fold.json"
            r2.mPluginFile = r1
            r2.initFoldableDeviceInfo()
            goto L54
        L4f:
            java.lang.String r1 = "adaptive_view_config_phone.json"
            r2.mPluginFile = r1
        L54:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.initDeviceInfo():void");
    }

    private void initFoldableDeviceInfo() throws NumberFormatException {
        int deviceWidthInner = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenwidthforopen", "-1"));
        int deviceHeightInner = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenhightforopen", "-1"));
        int deviceWidthOuter = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenwidthforfold", "-1"));
        int deviceHeightOuter = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenhightforfold", "-1"));
        this.mDeviceWidthRatio = deviceWidthOuter != 0 ? deviceWidthInner / deviceWidthOuter : 1.0f;
        this.mDeviceHeightRatio = deviceHeightOuter != 0 ? deviceHeightInner / deviceHeightOuter : 1.0f;
        debugService("initFoldableDeviceInfo, widthInner=" + deviceWidthInner + ", heightInner=" + deviceHeightInner + ", widthOuter=" + deviceWidthOuter + ", heightOuter=" + deviceHeightOuter + ", widthRatio=" + this.mDeviceWidthRatio + ", heightRatio=" + this.mDeviceHeightRatio);
    }

    private void initConfigManager() {
        VivoFrameworkFactory mVivoFrameworkFactory;
        if (this.mConfigurationManager == null && (mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl()) != null) {
            this.mConfigurationManager = mVivoFrameworkFactory.getConfigurationManager();
        }
    }

    /* renamed from: com.vivo.services.adaptiveui.AdaptiveUiService$2, reason: invalid class name */
    class AnonymousClass2 extends ConfigurationObserver {
        AnonymousClass2() {
        }

        public void onConfigChange(String file, String name) {
            AdaptiveUiService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            if (AdaptiveUiService.this.mConfigurationManager != null) {
                try {
                    AdaptiveUiService.printService("get config file form online");
                    File onlineFile = Environment.buildPath(Environment.getDataDirectory(), new String[]{AdaptiveUiService.ADAPTIVE_ONLINE_DIR, AdaptiveUiService.VIEW_CONFIG_ONLINE_FILE});
                    AdaptiveUiService.this.mConfigRawFileContent = AdaptiveUiService.this.mConfigurationManager.getRawFileContent(onlineFile.getPath());
                    AdaptiveUiService.this.mConfigFileContent = AdaptiveUiService.this.mConfigRawFileContent.getFileContent();
                    AdaptiveUiService.this.parseConfigFileContent(AdaptiveUiService.this.mConfigFileContent, true);
                    AdaptiveUiService.this.updateVersionAndConfigInfo();
                    AdaptiveUiService.this.updateSettingsState();
                } catch (Exception e) {
                    AdaptiveUiService.debugService("mConfigFileObserver e = " + e);
                }
            }
        }
    }

    /* renamed from: com.vivo.services.adaptiveui.AdaptiveUiService$3, reason: invalid class name */
    class AnonymousClass3 extends ConfigurationObserver {
        AnonymousClass3() {
        }

        public void onConfigChange(String file, String name) {
            AdaptiveUiService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            if (AdaptiveUiService.this.mConfigurationManager != null) {
                AdaptiveUiService.printService("get evaluate file form online");
                AdaptiveUiService.this.mWebViewEvaluateContent = AdaptiveUiService.this.mConfigurationManager.getRawFileContent(AdaptiveUiService.WEBVIEW_EVALUATE_ONLINE);
                if (AdaptiveUiService.this.mWebViewEvaluateContent != null) {
                    AdaptiveUiService.this.mWebViewEvaluateString = AdaptiveUiService.this.mWebViewEvaluateContent.getFileContent();
                }
            }
        }
    }

    public boolean isAppEnabledAdaptive(String name) {
        AppConfig info;
        if (FEATURE_SUPPORT) {
            return (TextUtils.isEmpty(name) || isInDisabledList(name) || (info = getAppConfigInfo(name)) == null || !info.hasAdaptiveConfig || !info.isAdaptiveVersionEnabled) ? false : true;
        }
        printService("don't support get state");
        return false;
    }

    public AppConfig getAppConfig(String pkgName) {
        AppConfig info;
        if (!FEATURE_SUPPORT) {
            printService("don't support isMetricsEnabled");
            return null;
        }
        synchronized (this.mAppConfigMapLock) {
            if (TextUtils.isEmpty(pkgName) || (info = getAppConfigInfo(pkgName)) == null) {
                return null;
            }
            boolean isInDisabledList = isInDisabledList(pkgName);
            boolean z = true;
            boolean defaultDisable = info.defaultDisable && isInNewAppList(pkgName);
            info.isAppAdaptiveEnabled = !defaultDisable && !isInDisabledList && info.hasAdaptiveConfig && info.isAdaptiveVersionEnabled;
            if (defaultDisable || isInDisabledList || !info.hasWebViewConfig || !info.isWebViewVersionEnabled) {
                z = false;
            }
            info.isWebViewVersionEnabled = z;
            info.isAppCrashed = isInCrashList(pkgName);
            return info;
        }
    }

    public String getWebViewEvaluateString() {
        if (TextUtils.isEmpty(this.mWebViewEvaluateString) && this.mWebViewEvaluateContent != null) {
            this.mWebViewEvaluateString = this.mWebViewEvaluateContent.getFileContent();
        }
        return this.mWebViewEvaluateString;
    }

    private void readWebViewEvaluateFromOnline() {
        if (this.mConfigurationManager != null) {
            this.mWebViewEvaluateContent = this.mConfigurationManager.getRawFileContent(WEBVIEW_EVALUATE_ONLINE);
            this.mConfigurationManager.registerObserver(this.mWebViewEvaluateContent, this.mWebViewEvaluateContentObserver);
        }
        getWebViewEvaluateString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readWebViewEvaluateFromPlugin() throws IOException {
        AssetManager assetManager;
        String str;
        if (!TextUtils.isEmpty(this.mWebViewEvaluateString)) {
            return;
        }
        try {
            ApplicationInfo applicationInfo = this.mPackageManager.getPackageInfo(PACKAGE_ADAPTIVEUI_PLUGIN, 786432).applicationInfo;
            Context appContext = this.mContext.createApplicationContext(applicationInfo, 4);
            if (appContext != null && (assetManager = appContext.getAssets()) != null) {
                InputStream inputStream = null;
                try {
                    try {
                        inputStream = assetManager.open(WEBVIEW_EVALUATE_PLUGIN);
                        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                        StringBuilder stringBuilder = new StringBuilder();
                        while (true) {
                            String line = reader.readLine();
                            if (line == null) {
                                break;
                            } else {
                                stringBuilder.append(line);
                            }
                        }
                        this.mWebViewEvaluateString = stringBuilder.toString();
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e) {
                                str = "readWebViewEvaluateFromPlugin error, " + e;
                                printService(str);
                            }
                        }
                    } catch (Exception e2) {
                        printService("readWebViewEvaluateFromPlugin error, " + e2);
                        addExceptionList("Plugin_WebView_FileNotFoundException");
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e3) {
                                str = "readWebViewEvaluateFromPlugin error, " + e3;
                                printService(str);
                            }
                        }
                    }
                } finally {
                }
            }
        } catch (Exception e4) {
            printService("readWebViewEvaluateFromPlugin error, " + e4);
            addExceptionList("Plugin_WebView_NameNotFoundException");
        }
    }

    private void readConfigFileFromOnline() throws JSONException {
        if (this.mConfigurationManager != null) {
            File onlineFile = Environment.buildPath(Environment.getDataDirectory(), new String[]{ADAPTIVE_ONLINE_DIR, VIEW_CONFIG_ONLINE_FILE});
            this.mConfigRawFileContent = this.mConfigurationManager.getRawFileContent(onlineFile.getPath());
            if (this.mConfigRawFileContent != null) {
                this.mConfigFileContent = this.mConfigRawFileContent.getFileContent();
                this.mConfigurationManager.registerObserver(this.mConfigRawFileContent, this.mConfigFileObserver);
                parseConfigFileContent(this.mConfigFileContent, true);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readConfigFileFromPlugin() throws IOException {
        AssetManager assetManager;
        String str;
        try {
            ApplicationInfo applicationInfo = this.mPackageManager.getPackageInfo(PACKAGE_ADAPTIVEUI_PLUGIN, 786432).applicationInfo;
            Context appContext = this.mContext.createApplicationContext(applicationInfo, 4);
            if (appContext != null && (assetManager = appContext.getAssets()) != null) {
                InputStream inputStream = null;
                try {
                    try {
                        inputStream = assetManager.open(this.mPluginFile);
                        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                        StringBuilder stringBuilder = new StringBuilder();
                        while (true) {
                            String line = reader.readLine();
                            if (line == null) {
                                break;
                            } else {
                                stringBuilder.append(line);
                            }
                        }
                        this.mConfigFileContent = stringBuilder.toString();
                        parseConfigFileContent(stringBuilder.toString(), false);
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e) {
                                str = "readConfigFileFromPlugin error, " + e;
                                debugService(str);
                            }
                        }
                    } catch (Exception e2) {
                        printService("readConfigFileFromPlugin error, " + e2);
                        addExceptionList("Plugin_FileNotFoundException");
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e3) {
                                str = "readConfigFileFromPlugin error, " + e3;
                                debugService(str);
                            }
                        }
                    }
                } finally {
                }
            }
        } catch (PackageManager.NameNotFoundException e4) {
            printService("readConfigFileFromPlugin error, " + e4);
            addExceptionList("Plugin_NameNotFoundException");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseConfigFileContent(String configContent, boolean fromOnline) throws JSONException {
        JSONArray appConfigsArray;
        String str;
        int nightCount;
        int landCount;
        int i;
        String str2;
        String str3;
        String str4;
        String str5;
        String str6;
        String str7;
        String str8;
        String str9;
        String str10;
        String str11;
        String str12;
        String str13;
        String str14;
        int nightCount2;
        String str15;
        String str16;
        String str17;
        String str18;
        String str19;
        String str20;
        boolean z;
        JSONObject activityConfigObject;
        String str21;
        JSONArray viewConfigsArray;
        String str22 = TAG_ADAPTIVE_MAX_WEB_VERSION_NAME;
        String str23 = TAG_ADAPTIVE_MIN_WEB_VERSION_NAME;
        String str24 = TAG_ADAPTIVE_MAX_VERSION_NAME;
        String str25 = TAG_ADAPTIVE_MIN_VERSION_NAME;
        String str26 = TAG_ADAPTIVE_DENSITY;
        String str27 = "version";
        String str28 = TAG_ADAPTIVE_GROUP;
        String str29 = TAG_ADAPTIVE_ENABLE_METRICS_WIDTH;
        String str30 = TAG_ADAPTIVE_CONFIG;
        String str31 = TAG_ADAPTIVE_ENABLE_METRICS;
        String str32 = TAG_ADAPTIVE_ACTIVITY_CONFIG;
        String str33 = TAG_ADAPTIVE_ENABLE_CONFIG;
        String str34 = TAG_ADAPTIVE_ENABLE_TABLET_LAND;
        if (fromOnline) {
            resetOnlineConfigMap();
        } else {
            resetSystemConfigMap();
        }
        if (TextUtils.isEmpty(configContent)) {
            return;
        }
        long startTime = System.currentTimeMillis();
        int webCount = 0;
        int adaptiveCount = 0;
        String str35 = "enable";
        try {
            str = TAG_ADAPTIVE_PRIORITY_DISABLE;
            appConfigsArray = new JSONArray(configContent);
            nightCount = 0;
            landCount = 0;
            i = 0;
        } catch (Exception e) {
            e = e;
        }
        while (true) {
            String str36 = str22;
            try {
                if (i >= appConfigsArray.length()) {
                    break;
                }
                try {
                    JSONObject appConfigObject = appConfigsArray.getJSONObject(i);
                    JSONArray appConfigsArray2 = appConfigsArray;
                    String packageName = appConfigObject.getString(TAG_ADAPTIVE_PACKAGE);
                    int i2 = i;
                    if (PKG_VERSION_NAME.equals(packageName)) {
                        try {
                            if (!appConfigObject.has(str27)) {
                                str2 = str29;
                                str3 = str33;
                                str4 = str24;
                                str5 = str25;
                                str6 = str26;
                                str7 = str27;
                                str8 = str28;
                                str9 = str30;
                                str10 = str34;
                                str11 = str35;
                                str12 = str36;
                                str13 = str31;
                                str14 = str23;
                                nightCount2 = nightCount;
                            } else if (fromOnline) {
                                this.mOnlineConfigVersion = Float.parseFloat(appConfigObject.getString(str27));
                                str2 = str29;
                                str3 = str33;
                                str4 = str24;
                                str5 = str25;
                                str6 = str26;
                                str7 = str27;
                                str8 = str28;
                                str9 = str30;
                                str10 = str34;
                                str11 = str35;
                                str12 = str36;
                                str13 = str31;
                                str14 = str23;
                                nightCount2 = nightCount;
                            } else {
                                this.mSystemConfigVersion = Float.parseFloat(appConfigObject.getString(str27));
                                str2 = str29;
                                str3 = str33;
                                str4 = str24;
                                str5 = str25;
                                str6 = str26;
                                str7 = str27;
                                str8 = str28;
                                str9 = str30;
                                str10 = str34;
                                str11 = str35;
                                str12 = str36;
                                str13 = str31;
                                str14 = str23;
                                nightCount2 = nightCount;
                            }
                        } catch (Exception e2) {
                            e = e2;
                        }
                    } else {
                        AppConfig appConfigInfo = new AppConfig();
                        str7 = str27;
                        appConfigInfo.hasModifyConfig = appConfigObject.has(str33) && appConfigObject.getBoolean(str33);
                        appConfigInfo.hasModifyMetrics = appConfigObject.has(str31) && appConfigObject.getBoolean(str31);
                        appConfigInfo.hasModifyMetricsWidth = appConfigObject.has(str29) && appConfigObject.getBoolean(str29);
                        if (appConfigInfo.hasModifyConfig || appConfigInfo.hasModifyMetrics || appConfigInfo.hasModifyMetricsWidth) {
                            appConfigInfo.hasAdaptiveConfig = true;
                        }
                        appConfigInfo.hasWebViewConfig = appConfigObject.has(TAG_ADAPTIVE_ENABLE_WEBVIEW) && appConfigObject.getBoolean(TAG_ADAPTIVE_ENABLE_WEBVIEW);
                        if (appConfigObject.has(TAG_ADAPTIVE_METRICS_WIDTH_PIXEL)) {
                            appConfigInfo.widthPixel = appConfigObject.getInt(TAG_ADAPTIVE_METRICS_WIDTH_PIXEL);
                        }
                        if (appConfigObject.has(TAG_ADAPTIVE_SCREEN_WIDTH_DP)) {
                            appConfigInfo.screenWidthDp = appConfigObject.getInt(TAG_ADAPTIVE_SCREEN_WIDTH_DP);
                        }
                        if (appConfigObject.has(str26)) {
                            appConfigInfo.density = Float.parseFloat(appConfigObject.getString(str26));
                        }
                        if (appConfigObject.has(TAG_ADAPTIVE_CUSTOM_PARAM)) {
                            JSONObject appCustomObject = appConfigObject.getJSONObject(TAG_ADAPTIVE_CUSTOM_PARAM);
                            str6 = str26;
                            jsonObjectToCustomInfo(appCustomObject, appConfigInfo.mCustomAppInfoMap);
                            appConfigInfo.hasGeneralModeConfig = true;
                        } else {
                            str6 = str26;
                        }
                        if (appConfigObject.has(str25)) {
                            appConfigInfo.minVersionName = appConfigObject.getString(str25);
                        }
                        if (appConfigObject.has(str24)) {
                            appConfigInfo.maxVersionName = appConfigObject.getString(str24);
                        }
                        if (appConfigObject.has(str23)) {
                            appConfigInfo.minWebVersionName = appConfigObject.getString(str23);
                        }
                        String str37 = str36;
                        if (appConfigObject.has(str37)) {
                            appConfigInfo.maxWebVersionName = appConfigObject.getString(str37);
                        }
                        str14 = str23;
                        appConfigInfo.isAdaptiveVersionEnabled = isVersionEnabled(packageName, appConfigInfo.minVersionName, appConfigInfo.maxVersionName);
                        appConfigInfo.isWebViewVersionEnabled = isVersionEnabled(packageName, appConfigInfo.minWebVersionName, appConfigInfo.maxWebVersionName);
                        String str38 = str;
                        appConfigInfo.defaultDisable = appConfigObject.has(str38) && appConfigObject.getBoolean(str38);
                        str10 = str34;
                        if (appConfigObject.has(str10) && appConfigObject.getBoolean(str10)) {
                            str = str38;
                            appConfigInfo.hasAdaptiveConfig = true;
                            landCount++;
                            str2 = str29;
                            str3 = str33;
                            str4 = str24;
                            str5 = str25;
                            str12 = str37;
                            str8 = str28;
                            str9 = str30;
                            str11 = str35;
                            str13 = str31;
                        } else {
                            str = str38;
                            String activityName = str32;
                            if (appConfigObject.has(activityName)) {
                                JSONArray activityConfigsArray = appConfigObject.getJSONArray(activityName);
                                int j = 0;
                                while (true) {
                                    str32 = activityName;
                                    if (j >= activityConfigsArray.length()) {
                                        break;
                                    }
                                    JSONArray activityConfigsArray2 = activityConfigsArray;
                                    JSONObject activityConfigObject2 = activityConfigsArray2.getJSONObject(j);
                                    ActivityConfig activityConfigInfo = new ActivityConfig();
                                    activityConfigsArray = activityConfigsArray2;
                                    String str39 = str24;
                                    JSONObject activityConfigObject3 = activityConfigObject2;
                                    String activityName2 = activityConfigObject3.getString(TAG_ADAPTIVE_ACTIVITY);
                                    String str40 = str25;
                                    String str41 = str35;
                                    boolean activityEnable = !activityConfigObject3.has(str41) || activityConfigObject3.getBoolean(str41);
                                    if (activityEnable) {
                                        str15 = str37;
                                        str16 = str33;
                                        activityConfigInfo.enableConfig = appConfigInfo.hasModifyConfig || (activityConfigObject3.has(str33) && activityConfigObject3.getBoolean(str33));
                                        activityConfigInfo.enableMetrics = appConfigInfo.hasModifyMetrics || (activityConfigObject3.has(str31) && activityConfigObject3.getBoolean(str31));
                                        activityConfigInfo.enableMetricsWidth = appConfigInfo.hasModifyMetricsWidth || (activityConfigObject3.has(str29) && activityConfigObject3.getBoolean(str29));
                                        if (activityConfigInfo.enableConfig || activityConfigInfo.enableMetrics || activityConfigInfo.enableMetricsWidth) {
                                            appConfigInfo.hasAdaptiveConfig = true;
                                        }
                                        if (activityConfigObject3.has(TAG_ADAPTIVE_CUSTOM_PARAM)) {
                                            JSONObject activityCustomObject = activityConfigObject3.getJSONObject(TAG_ADAPTIVE_CUSTOM_PARAM);
                                            str17 = str29;
                                            jsonObjectToCustomInfo(activityCustomObject, activityConfigInfo.mCustomActivityInfoMap);
                                            activityConfigInfo.hasGeneralModeConfig = true;
                                        } else {
                                            str17 = str29;
                                        }
                                        String str42 = str30;
                                        if (activityConfigObject3.has(str42)) {
                                            JSONArray viewConfigsArray2 = activityConfigObject3.getJSONArray(str42);
                                            str18 = str42;
                                            int k = 0;
                                            while (true) {
                                                str19 = str31;
                                                if (k >= viewConfigsArray2.length()) {
                                                    break;
                                                }
                                                JSONObject viewConfigObject = viewConfigsArray2.getJSONObject(k);
                                                boolean groupEnable = !viewConfigObject.has(str41) || viewConfigObject.getBoolean(str41);
                                                if (groupEnable) {
                                                    activityConfigObject = activityConfigObject3;
                                                    String str43 = str28;
                                                    if (viewConfigObject.has(str43)) {
                                                        JSONArray groupConfigsArray = viewConfigObject.getJSONArray(str43);
                                                        str21 = str43;
                                                        int l = 0;
                                                        while (true) {
                                                            viewConfigsArray = viewConfigsArray2;
                                                            if (l < groupConfigsArray.length()) {
                                                                JSONArray groupConfigsArray2 = groupConfigsArray;
                                                                JSONObject groupConfigObject = groupConfigsArray2.getJSONObject(l);
                                                                groupConfigsArray = groupConfigsArray2;
                                                                boolean viewEnable = !groupConfigObject.has(str41) || groupConfigObject.getBoolean(str41);
                                                                if (viewEnable) {
                                                                    parseViewConfigContent(groupConfigObject, activityConfigInfo);
                                                                }
                                                                l++;
                                                                viewConfigsArray2 = viewConfigsArray;
                                                            }
                                                        }
                                                    } else {
                                                        str21 = str43;
                                                        viewConfigsArray = viewConfigsArray2;
                                                        parseViewConfigContent(viewConfigObject, activityConfigInfo);
                                                    }
                                                } else {
                                                    activityConfigObject = activityConfigObject3;
                                                    str21 = str28;
                                                    viewConfigsArray = viewConfigsArray2;
                                                }
                                                k++;
                                                viewConfigsArray2 = viewConfigsArray;
                                                str31 = str19;
                                                activityConfigObject3 = activityConfigObject;
                                                str28 = str21;
                                            }
                                            str20 = str28;
                                            if (activityConfigInfo.hasAdaptiveConfig) {
                                                if (!appConfigInfo.hasAdaptiveConfig) {
                                                    appConfigInfo.hasAdaptiveConfig = true;
                                                }
                                                if (!appConfigInfo.hasViewAdaptiveStrategy) {
                                                    appConfigInfo.hasViewAdaptiveStrategy = true;
                                                }
                                            }
                                            if (!activityConfigInfo.hasNightModeConfig || appConfigInfo.hasNightModeConfig) {
                                                z = true;
                                            } else {
                                                z = true;
                                                appConfigInfo.hasNightModeConfig = true;
                                            }
                                            if (activityConfigInfo.hasCarModeConfig && !appConfigInfo.hasCarModeConfig) {
                                                appConfigInfo.hasCarModeConfig = (activityConfigInfo.hasCarModeConfig && appConfigInfo.isAdaptiveVersionEnabled) ? z : false;
                                            }
                                            if (activityConfigInfo.hasGeneralModeConfig && !appConfigInfo.hasGeneralModeConfig) {
                                                appConfigInfo.hasGeneralModeConfig = (activityConfigInfo.hasGeneralModeConfig && appConfigInfo.isAdaptiveVersionEnabled) ? z : false;
                                            }
                                            if (activityConfigInfo.hasSplitScreenModeConfig && !appConfigInfo.hasSplitScreenModeConfig) {
                                                appConfigInfo.hasSplitScreenModeConfig = (activityConfigInfo.hasSplitScreenModeConfig && appConfigInfo.isAdaptiveVersionEnabled) ? z : false;
                                            }
                                            appConfigInfo.appActivityConfig.put(activityName2, activityConfigInfo);
                                        } else {
                                            str18 = str42;
                                            str19 = str31;
                                            str20 = str28;
                                        }
                                    } else {
                                        str17 = str29;
                                        str16 = str33;
                                        str15 = str37;
                                        str20 = str28;
                                        str18 = str30;
                                        str19 = str31;
                                    }
                                    j++;
                                    str35 = str41;
                                    str31 = str19;
                                    activityName = str32;
                                    str25 = str40;
                                    str29 = str17;
                                    str24 = str39;
                                    str37 = str15;
                                    str33 = str16;
                                    str30 = str18;
                                    str28 = str20;
                                }
                                str2 = str29;
                                str3 = str33;
                                str4 = str24;
                                str5 = str25;
                                str12 = str37;
                                str8 = str28;
                                str9 = str30;
                                str11 = str35;
                                str13 = str31;
                                if (DEBUG_ADAPTIVE_UI_SERVICE) {
                                    debugService("parseConfig, pkg=" + packageName + ", hasAdaptiveConfig=" + appConfigInfo.hasAdaptiveConfig + ", isAdaptiveVersionEnabled=" + appConfigInfo.isAdaptiveVersionEnabled + ", hasWebViewConfig=" + appConfigInfo.hasWebViewConfig + ", isWebViewVersionEnabled=" + appConfigInfo.isWebViewVersionEnabled + ", hasViewAdaptiveStategy=" + appConfigInfo.hasViewAdaptiveStrategy + ", hasNightModeConfig=" + appConfigInfo.hasNightModeConfig + ", hasCarModeConfig=" + appConfigInfo.hasCarModeConfig + ", hasGeneralModeConfig=" + appConfigInfo.hasGeneralModeConfig + ",hasSplitScreenModeConfig=" + appConfigInfo.hasSplitScreenModeConfig);
                                }
                            } else {
                                str2 = str29;
                                str3 = str33;
                                str32 = activityName;
                                str4 = str24;
                                str5 = str25;
                                str12 = str37;
                                str8 = str28;
                                str9 = str30;
                                str11 = str35;
                                str13 = str31;
                            }
                            if (fromOnline) {
                                addOnlineConfigMap(packageName, appConfigInfo);
                            } else {
                                addSystemConfigMap(packageName, appConfigInfo);
                            }
                            if (DEBUG_ADAPTIVE_UI_SERVICE) {
                                if (appConfigInfo.hasAdaptiveConfig) {
                                    adaptiveCount++;
                                }
                                if (appConfigInfo.hasWebViewConfig) {
                                    webCount++;
                                }
                                if (appConfigInfo.hasNightModeConfig) {
                                    nightCount++;
                                }
                            } else {
                                nightCount2 = nightCount;
                            }
                        }
                        i = i2 + 1;
                        str35 = str11;
                        str34 = str10;
                        str31 = str13;
                        str23 = str14;
                        appConfigsArray = appConfigsArray2;
                        str27 = str7;
                        str26 = str6;
                        str25 = str5;
                        str29 = str2;
                        str24 = str4;
                        str22 = str12;
                        str33 = str3;
                        str30 = str9;
                        str28 = str8;
                    }
                    nightCount = nightCount2;
                    i = i2 + 1;
                    str35 = str11;
                    str34 = str10;
                    str31 = str13;
                    str23 = str14;
                    appConfigsArray = appConfigsArray2;
                    str27 = str7;
                    str26 = str6;
                    str25 = str5;
                    str29 = str2;
                    str24 = str4;
                    str22 = str12;
                    str33 = str3;
                    str30 = str9;
                    str28 = str8;
                } catch (Exception e3) {
                    e = e3;
                }
            } catch (Exception e4) {
                e = e4;
            }
            printService("parseConfigContent error, " + e);
            return;
        }
        int nightCount3 = nightCount;
        try {
            if (!DEBUG_ADAPTIVE_UI_SERVICE) {
                return;
            }
            try {
                try {
                    try {
                        debugService("parseConfigContent, costs " + (System.currentTimeMillis() - startTime) + "ms, adaptiveCount=" + adaptiveCount + ", webCount=" + webCount + ", nightCount=" + nightCount3 + ", landCount=" + landCount);
                    } catch (Exception e5) {
                        e = e5;
                    }
                } catch (Exception e6) {
                    e = e6;
                }
            } catch (Exception e7) {
                e = e7;
            }
        } catch (Exception e8) {
            e = e8;
        }
    }

    private void jsonObjectToCustomInfo(JSONObject jsonObject, Map<String, String> hashMap) throws Exception {
        Iterator<String> keys = jsonObject.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            String value = jsonObject.getString(key);
            hashMap.put(key, value);
        }
    }

    private void parseViewConfigContent(JSONObject viewConfig, ActivityConfig activityConfig) throws Exception {
        String viewName = viewConfig.getString(TAG_ADAPTIVE_VIEW);
        ArrayList arrayList = new ArrayList();
        JSONArray strategies = viewConfig.getJSONArray(TAG_ADAPTIVE_STRATEGY);
        for (int i = 0; i < strategies.length(); i++) {
            JSONObject strategy = strategies.getJSONObject(i);
            AdaptiveViewStrategy adaptiveViewStrategy = new AdaptiveViewStrategy(strategy.has(TAG_ADAPTIVE_TYPE) ? strategy.getString(TAG_ADAPTIVE_TYPE) : AdaptiveConstant.VIEW_STRSTEGY_DEFAULT_STR, strategy.has(TAG_ADAPTIVE_PARAM) ? strategy.getString(TAG_ADAPTIVE_PARAM) : AdaptiveConstant.VIEW_STRSTEGY_DEFAULT_STR, strategy.has(TAG_ADAPTIVE_TIME) ? strategy.getString(TAG_ADAPTIVE_TIME) : AdaptiveConstant.VIEW_STRSTEGY_DEFAULT_STR, strategy.has(TAG_ADAPTIVE_OPTIONAL) ? strategy.getString(TAG_ADAPTIVE_OPTIONAL) : AdaptiveConstant.VIEW_STRSTEGY_DEFAULT_STR, strategy.has(TAG_ADAPTIVE_SCENE) ? strategy.getString(TAG_ADAPTIVE_SCENE) : "AU");
            setViewStrategyExecuteTime(adaptiveViewStrategy);
            if (adaptiveViewStrategy.getScene().equals("NM")) {
                activityConfig.hasNightModeConfig = true;
            }
            if (adaptiveViewStrategy.getScene().equals("AU")) {
                activityConfig.hasAdaptiveConfig = true;
            }
            if (adaptiveViewStrategy.getScene().equals("CM")) {
                activityConfig.hasCarModeConfig = true;
            }
            if (adaptiveViewStrategy.getScene().equals("GM")) {
                activityConfig.hasGeneralModeConfig = true;
            }
            if (adaptiveViewStrategy.getScene().equals("SM")) {
                activityConfig.hasSplitScreenModeConfig = true;
            }
            arrayList.add(adaptiveViewStrategy);
        }
        activityConfig.mViewConfig.put(viewName, arrayList);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:67:0x00f9  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setViewStrategyExecuteTime(vivo.app.adaptiveui.manager.AdaptiveViewStrategy r4) {
        /*
            Method dump skipped, instructions count: 402
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.setViewStrategyExecuteTime(vivo.app.adaptiveui.manager.AdaptiveViewStrategy):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVersionAndConfigInfo() throws NumberFormatException {
        if (this.mSystemConfigVersion > this.mOnlineConfigVersion) {
            this.mAppConfigMap = this.mSystemConfigMap;
        } else if (this.mSystemConfigVersion < this.mOnlineConfigVersion || !TextUtils.isEmpty(this.mConfigFileContent)) {
            this.mAppConfigMap = this.mOnlineConfigMap;
        } else {
            this.mAppConfigMap = this.mSystemConfigMap;
        }
        this.mCurrentConfigVersion = Math.max(this.mSystemConfigVersion, this.mOnlineConfigVersion);
        printService("updateVersionAndConfigInfo, system=" + this.mSystemConfigVersion + ", online=" + this.mOnlineConfigVersion);
        readConfigVersion();
        saveConfigVersion();
    }

    private void resetOnlineConfigMap() {
        synchronized (this.mOnlineConfigMapLock) {
            this.mOnlineConfigMap.clear();
        }
    }

    private void resetSystemConfigMap() {
        synchronized (this.mSystemConfigMapLock) {
            this.mSystemConfigMap.clear();
        }
    }

    private void addOnlineConfigMap(String name, AppConfig state) {
        synchronized (this.mOnlineConfigMapLock) {
            this.mOnlineConfigMap.put(name, state);
        }
    }

    private void addSystemConfigMap(String name, AppConfig state) {
        synchronized (this.mSystemConfigMapLock) {
            this.mSystemConfigMap.put(name, state);
        }
    }

    private void addAppConfig(String name, AppConfig state) {
        synchronized (this.mAppConfigMapLock) {
            this.mAppConfigMap.put(name, state);
        }
    }

    private AppConfig getAppConfigInfo(String name) {
        synchronized (this.mAppConfigMapLock) {
            if (this.mAppConfigMap.containsKey(name)) {
                return this.mAppConfigMap.get(name);
            }
            return null;
        }
    }

    private AppConfig getAdaptiveConfigMap(String name) {
        if (TextUtils.isEmpty(name)) {
            return null;
        }
        AppConfig info = getAppConfigInfo(name);
        if (info == null) {
            return new AppConfig();
        }
        return info;
    }

    private boolean isInAppConfigMap(String name) {
        synchronized (this.mAppConfigMapLock) {
            return this.mAppConfigMap.containsKey(name);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isDefaultDisable(String name) {
        AppConfig info = getAppConfigInfo(name);
        if (info != null) {
            return info.defaultDisable;
        }
        return false;
    }

    public String getPluginPath() {
        if (this.mPluginPath == null) {
            updatePluginPath();
        }
        debugService("getPluginPath, pluginPath=" + this.mPluginPath);
        return this.mPluginPath;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePluginPath() {
        try {
            ApplicationInfo applicationInfo = this.mPackageManager.getPackageInfo(PACKAGE_ADAPTIVEUI_PLUGIN, 786432).applicationInfo;
            Context appContext = this.mContext.createApplicationContext(applicationInfo, 4);
            if (appContext != null) {
                this.mPluginPath = appContext.getApplicationInfo().sourceDir + VivoWmsFoldUiUtil.COLON_SEPARATOR + appContext.getApplicationInfo().dataDir;
            }
        } catch (PackageManager.NameNotFoundException e) {
            addExceptionList("PluginPath_NameNotFoundException");
            printService("getPluginPath error, " + e);
        }
    }

    public Map<String, ActivityConfig> getAppActivityConfig(String packageName) {
        AppConfig info;
        synchronized (this.mAppConfigMapLock) {
            if (this.mAppConfigMap.containsKey(packageName) && (info = this.mAppConfigMap.get(packageName)) != null) {
                return info.appActivityConfig;
            }
            return null;
        }
    }

    public void updateExecuteState(List<String> configs, String pkgName, String activityName) {
        if (!FEATURE_SUPPORT) {
            printService("don't support updateExecuteState");
            return;
        }
        if (configs == null) {
            return;
        }
        synchronized (this.mAppConfigMapLock) {
            if (!TextUtils.isEmpty(pkgName) && this.mAppConfigMap.containsKey(pkgName)) {
                AppConfig info = this.mAppConfigMap.get(pkgName);
                if (info != null) {
                    ActivityConfig activityConfig = (ActivityConfig) info.appActivityConfig.get(activityName);
                    activityConfig.mUnExecutedViewList.clear();
                    activityConfig.addUnExecutedViewList(configs);
                }
            }
        }
    }

    private void updateDebugConfig() throws JSONException, IOException {
        resetAppCrashList();
        parseConfigFileContent(readDebugConfigContent(Environment.getDataDirectory(), ADAPTIVE_ONLINE_DIR), true);
        this.mAppConfigMap = this.mOnlineConfigMap;
        readWebViewEvaluateFromPlugin();
        updateSettingsState();
        notifyAdaptiveChanged(1);
    }

    private String readDebugConfigContent(File firstDir, String secDir) throws IOException {
        StringBuilder sb;
        InputStream inputStream = null;
        String configString = null;
        try {
            try {
                File configFile = Environment.buildPath(firstDir, new String[]{secDir, VIEW_CONFIG_DEBUG_FILE});
                inputStream = new FileInputStream(configFile);
                byte[] buffer = new byte[inputStream.available()];
                inputStream.read(buffer);
                configString = new String(buffer);
            } catch (Exception e) {
                printService("readConfigContent error, " + e);
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (IOException e2) {
                        e = e2;
                        sb = new StringBuilder();
                        printService(sb.append("readConfigContent close error, ").append(e).toString());
                        return configString;
                    }
                }
            }
            try {
                inputStream.close();
            } catch (IOException e3) {
                e = e3;
                sb = new StringBuilder();
                printService(sb.append("readConfigContent close error, ").append(e).toString());
                return configString;
            }
            return configString;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e4) {
                    printService("readConfigContent close error, " + e4);
                }
            }
            throw th;
        }
    }

    public AdaptiveDeviceInfo getDeviceInfo(String pkgName) {
        AdaptiveDeviceInfo deviceInfo = new AdaptiveDeviceInfo();
        deviceInfo.setDeviceWidthRatio(this.mDeviceWidthRatio);
        deviceInfo.setDeviceHeightRatio(this.mDeviceHeightRatio);
        AppConfig info = getAppConfigInfo(pkgName);
        if (info != null) {
            deviceInfo.setConfiguredConfigWidth(info.screenWidthDp);
            deviceInfo.setConfiguredMetricsWidth(info.widthPixel);
            deviceInfo.setConfiguredDisplayDensity(info.density);
        }
        return deviceInfo;
    }

    public void processCrashEvent(String pkgName, String exceptionMessage, String stackTrace) {
        boolean match = false;
        String reason = "";
        if (!TextUtils.isEmpty(exceptionMessage)) {
            Iterator<String> it = TARGET_EXCEPTION_LIST.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                String target = it.next();
                if (exceptionMessage.contains(target)) {
                    match = true;
                    reason = "match target";
                    break;
                }
            }
        }
        if (!match && !TextUtils.isEmpty(stackTrace) && stackTrace.contains("adaptiveui")) {
            match = true;
            reason = "match adaptiveui";
        }
        if (match) {
            addAppCrashList(pkgName, reason);
            saveAppCrashList();
        } else {
            increaseAppCrash(pkgName);
        }
        if (DEBUG_ADAPTIVE_UI_SERVICE) {
            debugService("processCrashEvent, pkg = " + pkgName + ", exceptionMessage = " + exceptionMessage + ", stackTrace = " + stackTrace);
        }
    }

    private void increaseAppCrash(String name) {
        synchronized (this.mAppCrashMapLock) {
            if (!TextUtils.isEmpty(name)) {
                AppCrashInfo crashInfo = getCrashInfo(name);
                crashInfo.increaseCount();
                this.mAppCrashMap.put(name, crashInfo);
                if (crashInfo.isCrashed()) {
                    saveAppCrashList();
                }
            }
        }
    }

    private void addAppCrashList(String name, String exceptionMsg) {
        synchronized (this.mAppCrashMapLock) {
            if (!TextUtils.isEmpty(name)) {
                AppCrashInfo crashInfo = getCrashInfo(name);
                crashInfo.setCrashed(true);
                crashInfo.setReason(exceptionMsg);
                this.mAppCrashMap.put(name, crashInfo);
            }
        }
    }

    public void addExceptionList(String message) {
        synchronized (this.mExceptionSetLock) {
            if (!TextUtils.isEmpty(message)) {
                this.mExceptionSet.add(message);
            }
        }
    }

    private AppCrashInfo getCrashInfo(String name) {
        AppCrashInfo crashInfo;
        synchronized (this.mAppCrashMapLock) {
            crashInfo = null;
            if (this.mAppCrashMap.containsKey(name)) {
                crashInfo = this.mAppCrashMap.get(name);
            }
            if (crashInfo == null) {
                crashInfo = new AppCrashInfo();
            }
        }
        return crashInfo;
    }

    private void removeCrashList(String pkgName) {
        synchronized (this.mAppCrashMapLock) {
            if (!TextUtils.isEmpty(pkgName)) {
                this.mAppCrashMap.remove(pkgName);
            }
        }
    }

    private boolean isInCrashList(String name) {
        AppCrashInfo crashInfo;
        synchronized (this.mAppCrashMapLock) {
            if (!this.mAppCrashMap.containsKey(name) || (crashInfo = this.mAppCrashMap.get(name)) == null) {
                return false;
            }
            return crashInfo.isCrashed();
        }
    }

    private void saveAppCrashList() {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                setAppCrashListToString();
                if (this.mContext != null) {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), SETTINGS_APP_CRASH_LIST, this.mAppCrashListString, this.mCurSystemUid);
                    printService("saveCrashList, mAppCrashListString = " + this.mAppCrashListString);
                }
            } catch (Exception e) {
                debugService("saveCrashList error, " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setAppCrashListToString() {
        StringBuilder strBuilder = new StringBuilder();
        for (Map.Entry<String, AppCrashInfo> entry : this.mAppCrashMap.entrySet()) {
            String name = entry.getKey();
            AppCrashInfo crashInfo = entry.getValue();
            if (crashInfo != null && crashInfo.isCrashed()) {
                strBuilder.append(name).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(crashInfo.getReason()).append(";");
            }
        }
        this.mAppCrashListString = strBuilder.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readAppCrashList() {
        try {
            if (this.mContext != null) {
                this.mAppCrashListString = Settings.System.getStringForUser(this.mContext.getContentResolver(), SETTINGS_APP_CRASH_LIST, this.mCurSystemUid);
                printService("readAppCrashList, mAppCrashListString = " + this.mAppCrashListString);
            }
            resetCrashList();
            if (!TextUtils.isEmpty(this.mAppCrashListString)) {
                String[] pkgSetInfo = this.mAppCrashListString.split(";");
                for (String pkgInfo : pkgSetInfo) {
                    String[] crashMessage = pkgInfo.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    String name = crashMessage[0];
                    String reason = crashMessage[1];
                    if (!TextUtils.isEmpty(name) && !this.mAppCrashMap.containsKey(name)) {
                        AppCrashInfo crashInfo = new AppCrashInfo();
                        crashInfo.setCrashed(true);
                        crashInfo.setReason(reason);
                        this.mAppCrashMap.put(name, crashInfo);
                    }
                }
            }
        } catch (Exception e) {
            printService("readAppCrashList error, " + e);
        }
    }

    private void resetAppCrashList() {
        resetCrashList();
        saveAppCrashList();
    }

    private void resetCrashList() {
        synchronized (this.mAppCrashMapLock) {
            this.mAppCrashMap.clear();
        }
    }

    private void readConfigVersion() throws NumberFormatException {
        try {
            if (this.mContext != null) {
                String lastConfigVersion = Settings.System.getStringForUser(this.mContext.getContentResolver(), SETTINGS_ADAPTIVE_CONFIG_VERSION, this.mCurSystemUid);
                printService("readConfigVersion, lastConfigVersion = " + lastConfigVersion + ", mCurrentConfigVersion = " + this.mCurrentConfigVersion);
                if (!TextUtils.isEmpty(lastConfigVersion)) {
                    float lastVersion = Float.parseFloat(lastConfigVersion);
                    if (this.mCurrentConfigVersion > lastVersion) {
                        resetAppCrashList();
                    }
                }
            }
        } catch (Exception e) {
            printService("readConfigVersion error, " + e);
        }
    }

    private void saveConfigVersion() {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                if (this.mContext != null) {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), SETTINGS_ADAPTIVE_CONFIG_VERSION, String.valueOf(this.mCurrentConfigVersion), this.mCurSystemUid);
                    printService("saveConfigVersion, mCurrentConfigVersion = " + this.mCurrentConfigVersion);
                }
            } catch (Exception e) {
                printService("saveConfigVersion error, " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void registerTimeChangeReceiver() {
        IntentFilter timeChangeFilter = new IntentFilter();
        timeChangeFilter.addAction("android.intent.action.DATE_CHANGED");
        this.mContext.registerReceiver(new TimeChangedReceiver(), timeChangeFilter);
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class TimeChangedReceiver extends BroadcastReceiver {
        private TimeChangedReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if ("android.intent.action.DATE_CHANGED".equals(intent.getAction())) {
                Calendar calendar = Calendar.getInstance();
                Random random = new Random();
                int randomTime = random.nextInt(7);
                if (calendar.get(11) == randomTime) {
                    try {
                        try {
                            if (AdaptiveUiService.this.mExecutor == null) {
                                AdaptiveUiService.this.mExecutor = Executors.newSingleThreadScheduledExecutor();
                            }
                            AdaptiveUiService.this.mExecutor.schedule(new Runnable() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService$TimeChangedReceiver$$ExternalSyntheticLambda0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    this.f$0.lambda$onReceive$0();
                                }
                            }, 0L, TimeUnit.SECONDS);
                        } catch (Exception e) {
                            AdaptiveUiService.printService("EventTransfer VCode error:" + e);
                            if (AdaptiveUiService.this.mExecutor != null) {
                            }
                        }
                        if (AdaptiveUiService.this.mExecutor != null) {
                            AdaptiveUiService.this.mExecutor.shutdown();
                        }
                        AdaptiveUiService.this.mExecutor = null;
                    } catch (Throwable th) {
                        if (AdaptiveUiService.this.mExecutor != null) {
                            AdaptiveUiService.this.mExecutor.shutdown();
                        }
                        AdaptiveUiService.this.mExecutor = null;
                        throw th;
                    }
                }
                if (calendar.get(11) == randomTime) {
                    final ArrayList<String> executeInfo = AdaptiveUiService.this.getVCodeExecuteInfo();
                    if (executeInfo.isEmpty()) {
                        return;
                    }
                    int intervalTime = 21600 / executeInfo.size();
                    final HashMap<String, String> paramMap = new HashMap<>();
                    paramMap.put("uuid", UUID.randomUUID().toString());
                    if (AdaptiveUiService.this.mExecutor == null) {
                        AdaptiveUiService.this.mExecutor = Executors.newSingleThreadScheduledExecutor();
                    }
                    AdaptiveUiService.this.mExecutor.scheduleAtFixedRate(new Runnable() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService.TimeChangedReceiver.1
                        int scheduleCount = 0;

                        @Override // java.lang.Runnable
                        public void run() {
                            if (this.scheduleCount < executeInfo.size()) {
                                String param = (String) executeInfo.get(this.scheduleCount);
                                paramMap.put(AdaptiveUiService.ADAPTIVE_EVENT_KEY, param);
                                EventTransfer.getInstance().singleEvent("F806", "F806|10001", System.currentTimeMillis(), 0L, paramMap);
                                this.scheduleCount++;
                                return;
                            }
                            if (AdaptiveUiService.this.mExecutor != null) {
                                AdaptiveUiService.this.mExecutor.shutdown();
                            }
                            AdaptiveUiService.this.mExecutor = null;
                        }
                    }, 0L, intervalTime, TimeUnit.SECONDS);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() {
            HashMap<String, String> crashParamMap = new HashMap<>();
            crashParamMap.put("uuid", UUID.randomUUID().toString());
            crashParamMap.putAll(AdaptiveUiService.this.getVCodeExceptionInfo());
            EventTransfer.getInstance().singleEvent("F806", "F806|10002", System.currentTimeMillis(), 0L, crashParamMap);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public HashMap<String, String> getVCodeExceptionInfo() {
        readAppCrashList();
        HashMap<String, String> crashMap = new HashMap<>();
        for (Map.Entry<String, AppCrashInfo> entry : this.mAppCrashMap.entrySet()) {
            String pkgName = entry.getKey();
            AppCrashInfo crashInfo = entry.getValue();
            if (crashInfo != null && crashInfo.isCrashed()) {
                crashMap.put(pkgName, crashInfo.getReason());
            }
        }
        StringBuilder builder = new StringBuilder();
        Iterator<String> it = this.mExceptionSet.iterator();
        while (it.hasNext()) {
            String message = it.next();
            if (message.startsWith("AppPlugin")) {
                String[] info = message.split("\\|");
                if (info.length >= 2) {
                    crashMap.put(info[0], info[1]);
                }
            } else {
                builder.append(message).append(";");
            }
        }
        crashMap.put("AdaptiveServicePlugin", builder.toString());
        return crashMap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public ArrayList<String> getVCodeExecuteInfo() {
        ArrayList<String> vCodeList = new ArrayList<>();
        for (Map.Entry<String, AppConfig> appEntry : this.mAppConfigMap.entrySet()) {
            String pkgName = appEntry.getKey();
            if (isInInstalledPkgList(pkgName)) {
                AppConfig appConfigInfo = appEntry.getValue();
                HashMap<String, ActivityConfig> appActivityConfig = appConfigInfo.appActivityConfig;
                for (Map.Entry<String, ActivityConfig> activityEntry : appActivityConfig.entrySet()) {
                    String activityName = activityEntry.getKey();
                    List<String> mUnExecutedViewList = activityEntry.getValue().mUnExecutedViewList;
                    for (String viewName : mUnExecutedViewList) {
                        vCodeList.add(pkgName + "+" + activityName + "+" + viewName);
                    }
                }
            }
        }
        return vCodeList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettingsState() {
        resetSettingsMap();
        getDisplayedAdaptiveMap();
        sendSettingsMapChanged();
    }

    private void resetSettingsMap() {
        synchronized (this.mSettingsMapLock) {
            this.mSettingsMap.clear();
        }
    }

    private boolean isInSettingsMap(String pkg) {
        synchronized (this.mSettingsMapLock) {
            return this.mSettingsMap.containsKey(pkg);
        }
    }

    private void resetDisabledList() {
        synchronized (this.mDisabledListLock) {
            this.mDisabledList.clear();
        }
    }

    private void addDisabledList(String name) {
        synchronized (this.mDisabledListLock) {
            if (!TextUtils.isEmpty(name) && !this.mDisabledList.contains(name)) {
                this.mDisabledList.add(name);
            }
        }
    }

    private void removeDisabledList(String name) {
        synchronized (this.mDisabledListLock) {
            if (!TextUtils.isEmpty(name) && this.mDisabledList.contains(name)) {
                this.mDisabledList.remove(name);
            }
        }
    }

    private boolean isInDisabledList(String name) {
        boolean zContains;
        synchronized (this.mDisabledListLock) {
            zContains = this.mDisabledList.contains(name);
        }
        return zContains;
    }

    public boolean updateDisplayedAdaptiveMap(String name, boolean isEnabled) {
        debugService("updateDisplayedAdaptiveMap, name = " + name + ", isEnabled = " + isEnabled);
        return updateSettingsMap(name, isEnabled, true, true);
    }

    private boolean updateSettingsMap(String name, boolean isEnabled, boolean needCheckPermission, boolean needSave) {
        if (!FEATURE_SUPPORT) {
            printService("don't support update adaptive map");
            return false;
        }
        if (needCheckPermission && !checkCallingPermission()) {
            printService("no permission to update adaptive map");
            return false;
        }
        if (TextUtils.isEmpty(name) || !isInAppConfigMap(name)) {
            return false;
        }
        synchronized (this.mSettingsMapLock) {
            this.mSettingsMap.put(name, Boolean.valueOf(isEnabled));
        }
        if (needSave) {
            if (isEnabled) {
                removeDisabledList(name);
                removeNewAppList(name);
                removeCrashList(name);
                saveAppCrashList();
            } else {
                addDisabledList(name);
            }
            saveDisabledList();
            saveNewAppList();
            return true;
        }
        return true;
    }

    private void saveDisabledList() {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                setDisabledListToString();
                if (this.mContext != null) {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), SETTINGS_DISABLED_LIST, this.mDisabledListString, this.mCurSystemUid);
                    printService("saveDisabledList, mDisabledListString = " + this.mDisabledListString);
                }
            } catch (Exception e) {
                debugService("saveDisabledList error, " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    private void setDisabledListToString() {
        StringBuilder strBuilder = new StringBuilder();
        if (this.mDisabledList != null) {
            Iterator<String> it = this.mDisabledList.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                strBuilder.append(pkg).append(";");
            }
        }
        this.mDisabledListString = strBuilder.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readDisabledList() {
        try {
            if (this.mContext != null) {
                this.mDisabledListString = Settings.System.getStringForUser(this.mContext.getContentResolver(), SETTINGS_DISABLED_LIST, this.mCurSystemUid);
                printService("readDisabledList, mDisabledListString = " + this.mDisabledListString);
            }
            resetDisabledList();
            if (!TextUtils.isEmpty(this.mDisabledListString)) {
                String[] pkgSet = this.mDisabledListString.split(";");
                for (String pkg : pkgSet) {
                    if (!TextUtils.isEmpty(pkg) && !this.mDisabledList.contains(pkg)) {
                        this.mDisabledList.add(pkg);
                    }
                }
            }
        } catch (Exception e) {
            printService("readDisabledList error, " + e);
        }
    }

    private void resetNewAppList() {
        synchronized (this.mNewAppListLock) {
            this.mNewAppList.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addNewAppList(String name) {
        synchronized (this.mNewAppListLock) {
            if (!TextUtils.isEmpty(name) && !this.mNewAppList.contains(name)) {
                this.mNewAppList.add(name);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeNewAppList(String name) {
        synchronized (this.mNewAppListLock) {
            if (!TextUtils.isEmpty(name)) {
                this.mNewAppList.remove(name);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isInNewAppList(String name) {
        boolean zContains;
        synchronized (this.mNewAppListLock) {
            zContains = this.mNewAppList.contains(name);
        }
        return zContains;
    }

    private void setNewAppListToString() {
        StringBuilder strBuilder = new StringBuilder();
        if (this.mNewAppList != null) {
            Iterator<String> it = this.mNewAppList.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                strBuilder.append(pkg).append(";");
            }
        }
        this.mNewAppListString = strBuilder.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readNewAppList() {
        try {
            if (this.mContext != null) {
                this.mNewAppListString = Settings.System.getStringForUser(this.mContext.getContentResolver(), SETTINGS_NEW_APP_LIST, this.mCurSystemUid);
                printService("readNewAppList, mNewAppListString=" + this.mNewAppListString);
            }
            resetNewAppList();
            if (!TextUtils.isEmpty(this.mNewAppListString)) {
                String[] pkgSet = this.mNewAppListString.split(";");
                for (String pkg : pkgSet) {
                    if (!TextUtils.isEmpty(pkg) && !this.mNewAppList.contains(pkg)) {
                        this.mNewAppList.add(pkg);
                    }
                }
            }
        } catch (Exception e) {
            printService("readNewAppList error, " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveNewAppList() {
        long callingId = Binder.clearCallingIdentity();
        try {
            try {
                setNewAppListToString();
                if (this.mContext != null) {
                    Settings.System.putStringForUser(this.mContext.getContentResolver(), SETTINGS_NEW_APP_LIST, this.mNewAppListString, this.mCurSystemUid);
                    printService("saveNewAppList, mNewAppListString=" + this.mNewAppListString);
                }
            } catch (Exception e) {
                debugService("saveNewAppList error, " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(callingId);
        }
    }

    public Map<String, Boolean> getDisplayedAdaptiveMap() {
        if (!FEATURE_SUPPORT) {
            printService("don't support get adaptive map");
            return null;
        }
        if (!checkCallingPermission()) {
            printService("no permission to get adaptive map");
            return null;
        }
        if (this.mSettingsMap.isEmpty()) {
            try {
                fillSettingsMap();
            } catch (Exception e) {
                printService("getDisplayedAdaptiveMap error, " + e);
            }
        }
        return this.mSettingsMap;
    }

    private void fillSettingsMap() {
        synchronized (this.mAppConfigMapLock) {
            this.mAppConfigMap.forEach(new BiConsumer() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$fillSettingsMap$1((String) obj, (AppConfig) obj2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillSettingsMap$1(String s, AppConfig adaptiveViewState) {
        boolean enabled = adaptiveViewState.hasAdaptiveConfig && adaptiveViewState.isAdaptiveVersionEnabled;
        if (!enabled && adaptiveViewState.hasWebViewConfig && adaptiveViewState.isWebViewVersionEnabled) {
            enabled = true;
        }
        boolean defaultDisable = adaptiveViewState.defaultDisable;
        if (defaultDisable && isInInstalledPkgList(s) && !isInNewAppList(s)) {
            defaultDisable = false;
        }
        if (enabled) {
            updateSettingsMap(s, (defaultDisable || isInDisabledList(s)) ? false : true, false, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettingsMap(String name, boolean defaultDisable) {
        AppConfig info;
        synchronized (this.mAppConfigMapLock) {
            if (this.mAppConfigMap.containsKey(name) && (info = this.mAppConfigMap.get(name)) != null) {
                boolean enabled = info.hasAdaptiveConfig && info.isAdaptiveVersionEnabled;
                if (!enabled && info.hasWebViewConfig && info.isWebViewVersionEnabled) {
                    enabled = true;
                }
                if (enabled) {
                    updateSettingsMap(name, (defaultDisable || isInDisabledList(name)) ? false : true, false, true);
                }
            }
        }
    }

    private void sendSettingsMapChanged() {
        if (this.mContext != null) {
            Intent intent = new Intent(INTENT_ADAPTIVE_UI_LIST_CHANGED);
            intent.setPackage("com.android.settings");
            this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        }
    }

    private void initInstalledPkgList() {
        PackageManager pkgManager;
        try {
            if (this.mContext != null && (pkgManager = this.mContext.getPackageManager()) != null) {
                List<PackageInfo> pkgInfoList = pkgManager.getInstalledPackages(0);
                synchronized (this.mInstalledPkgList) {
                    for (PackageInfo info : pkgInfoList) {
                        this.mInstalledPkgList.add(info.packageName);
                    }
                }
            }
        } catch (Exception e) {
            printService("initInstalledPkgList error, " + e);
        }
    }

    private boolean isInInstalledPkgList(String pkg) {
        boolean isInstalledPkg;
        synchronized (this.mInstalledPkgList) {
            isInstalledPkg = this.mInstalledPkgList.contains(pkg);
        }
        return isInstalledPkg;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addInstalledPkg(String pkg) {
        synchronized (this.mInstalledPkgList) {
            if (!this.mInstalledPkgList.contains(pkg)) {
                this.mInstalledPkgList.add(pkg);
                debugService("addInstalledPkg " + pkg);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeInstalledPkg(String pkg) {
        synchronized (this.mInstalledPkgList) {
            if (this.mInstalledPkgList.contains(pkg)) {
                this.mInstalledPkgList.remove(pkg);
                debugService("removeInstalledPkg " + pkg);
            }
        }
    }

    private void registerPkgChangeReceiver() {
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction("android.intent.action.PACKAGE_ADDED");
        pkgFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        pkgFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        pkgFilter.addDataScheme("package");
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.adaptiveui.AdaptiveUiService.4
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:20:0x003c  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r7, android.content.Intent r8) throws java.io.IOException, java.lang.NumberFormatException {
                /*
                    r6 = this;
                    if (r8 == 0) goto La3
                    java.lang.String r0 = r8.getAction()
                    android.net.Uri r1 = r8.getData()
                    if (r1 == 0) goto L11
                    java.lang.String r2 = r1.getSchemeSpecificPart()
                    goto L12
                L11:
                    r2 = 0
                L12:
                    if (r0 == 0) goto La3
                    int r3 = r0.hashCode()
                    r4 = 0
                    r5 = 1
                    switch(r3) {
                        case -810471698: goto L32;
                        case 525384130: goto L28;
                        case 1544582882: goto L1e;
                        default: goto L1d;
                    }
                L1d:
                    goto L3c
                L1e:
                    java.lang.String r3 = "android.intent.action.PACKAGE_ADDED"
                    boolean r3 = r0.equals(r3)
                    if (r3 == 0) goto L1d
                    r3 = r4
                    goto L3d
                L28:
                    java.lang.String r3 = "android.intent.action.PACKAGE_REMOVED"
                    boolean r3 = r0.equals(r3)
                    if (r3 == 0) goto L1d
                    r3 = 2
                    goto L3d
                L32:
                    java.lang.String r3 = "android.intent.action.PACKAGE_REPLACED"
                    boolean r3 = r0.equals(r3)
                    if (r3 == 0) goto L1d
                    r3 = r5
                    goto L3d
                L3c:
                    r3 = -1
                L3d:
                    switch(r3) {
                        case 0: goto L64;
                        case 1: goto L47;
                        case 2: goto L41;
                        default: goto L40;
                    }
                L40:
                    goto La3
                L41:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4533$$Nest$mremoveInstalledPkg(r3, r2)
                    goto La3
                L47:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    boolean r3 = com.vivo.services.adaptiveui.AdaptiveUiService.m4526$$Nest$misInNewAppList(r3, r2)
                    if (r3 == 0) goto L5e
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4534$$Nest$mremoveNewAppList(r3, r2)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4535$$Nest$msaveNewAppList(r3)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4537$$Nest$mupdateSettingsMap(r3, r2, r4)
                L5e:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4540$$Nest$mupdateVersionFilter(r3, r2)
                    goto La3
                L64:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4521$$Nest$maddInstalledPkg(r3, r2)
                    java.lang.String r3 = "vivo.app.adaptiveui.plugin"
                    boolean r3 = r3.equals(r2)
                    if (r3 == 0) goto L86
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4536$$Nest$mupdatePluginPath(r3)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4529$$Nest$mreadConfigFileFromPlugin(r3)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4539$$Nest$mupdateVersionAndConfigInfo(r3)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4532$$Nest$mreadWebViewEvaluateFromPlugin(r3)
                L86:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    boolean r3 = com.vivo.services.adaptiveui.AdaptiveUiService.m4525$$Nest$misDefaultDisable(r3, r2)
                    if (r3 == 0) goto L9d
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4522$$Nest$maddNewAppList(r3, r2)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4535$$Nest$msaveNewAppList(r3)
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4537$$Nest$mupdateSettingsMap(r3, r2, r5)
                L9d:
                    com.vivo.services.adaptiveui.AdaptiveUiService r3 = com.vivo.services.adaptiveui.AdaptiveUiService.this
                    com.vivo.services.adaptiveui.AdaptiveUiService.m4540$$Nest$mupdateVersionFilter(r3, r2)
                La3:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.AnonymousClass4.onReceive(android.content.Context, android.content.Intent):void");
            }
        }, pkgFilter);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVersionFilter(String name) {
        boolean isVersionEnabled;
        boolean isVersionEnabled2;
        if (!TextUtils.isEmpty(name)) {
            boolean isEnabledMapChanged = false;
            boolean isWebViewMapChanged = false;
            AppConfig info = getAppConfigInfo(name);
            if (info != null) {
                if (info.hasAdaptiveConfig && info.isAdaptiveVersionEnabled != (isVersionEnabled2 = isVersionEnabled(name, info.minVersionName, info.maxVersionName))) {
                    info.isAdaptiveVersionEnabled = isVersionEnabled2;
                    isEnabledMapChanged = true;
                }
                if (info.hasWebViewConfig && info.isWebViewVersionEnabled != (isVersionEnabled = isVersionEnabled(name, info.minWebVersionName, info.maxWebVersionName))) {
                    info.isWebViewVersionEnabled = isVersionEnabled;
                    isWebViewMapChanged = true;
                }
            }
            if (isEnabledMapChanged || isWebViewMapChanged) {
                updateSettingsState();
            }
        }
    }

    private boolean isVersionEnabled(String name, String minVersionName, String maxVersionName) {
        PackageInfo info;
        try {
            if ((TextUtils.isEmpty(minVersionName) && TextUtils.isEmpty(maxVersionName)) || this.mPackageManager == null || !isInInstalledPkgList(name) || (info = this.mPackageManager.getPackageInfo(name, 0)) == null) {
                return true;
            }
            String curVersionName = info.versionName;
            boolean isVersionNameEnabled = true;
            if (!TextUtils.isEmpty(minVersionName) && compareVersion(curVersionName, minVersionName) == -1) {
                isVersionNameEnabled = false;
            }
            if (isVersionNameEnabled && !TextUtils.isEmpty(maxVersionName)) {
                if (compareVersion(curVersionName, maxVersionName) == 1) {
                    isVersionNameEnabled = false;
                }
            }
            boolean isEnabled = isVersionNameEnabled;
            return isEnabled;
        } catch (Exception e) {
            printService("isVersionEnabled error, name = " + name + ", " + e);
            return true;
        }
    }

    /* JADX WARN: Incorrect condition in loop: B:24:0x0052 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int compareVersion(java.lang.String r11, java.lang.String r12) {
        /*
            r10 = this;
            boolean r0 = android.text.TextUtils.isEmpty(r11)
            r1 = -1
            if (r0 != 0) goto L65
            boolean r0 = android.text.TextUtils.isEmpty(r12)
            if (r0 != 0) goto L65
            boolean r0 = r11.equals(r12)
            r2 = 0
            if (r0 == 0) goto L15
            return r2
        L15:
            java.lang.String r0 = "\\."
            java.lang.String[] r3 = r11.split(r0)
            java.lang.String[] r0 = r12.split(r0)
            int r4 = r3.length
            int r5 = r0.length
            int r4 = java.lang.Math.min(r4, r5)
            r5 = 0
            r6 = 0
        L27:
            if (r5 >= r4) goto L3c
            if (r6 != 0) goto L3c
            r7 = r3[r5]
            int r7 = java.lang.Integer.parseInt(r7)
            r8 = r0[r5]
            int r8 = java.lang.Integer.parseInt(r8)
            int r6 = r7 - r8
            int r5 = r5 + 1
            goto L27
        L3c:
            r7 = 1
            if (r6 != 0) goto L61
            r8 = 0
            r8 = r5
        L41:
            int r9 = r3.length
            if (r8 >= r9) goto L50
            r9 = r3[r8]
            int r9 = java.lang.Integer.parseInt(r9)
            if (r9 <= 0) goto L4d
            return r7
        L4d:
            int r8 = r8 + 1
            goto L41
        L50:
            r7 = r5
        L51:
            int r8 = r0.length
            if (r7 >= r8) goto L60
            r8 = r0[r7]
            int r8 = java.lang.Integer.parseInt(r8)
            if (r8 <= 0) goto L5d
            return r1
        L5d:
            int r7 = r7 + 1
            goto L51
        L60:
            return r2
        L61:
            if (r6 <= 0) goto L64
            r1 = r7
        L64:
            return r1
        L65:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.compareVersion(java.lang.String, java.lang.String):int");
    }

    private boolean checkCallingPermission() {
        return isSystemUid() || isSystemApp();
    }

    private boolean isSystemUid() {
        int callUid = Binder.getCallingUid();
        return callUid == 1000 || callUid == 0;
    }

    /* JADX WARN: Removed duplicated region for block: B:17:0x0038  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean isSystemApp() throws android.content.pm.PackageManager.NameNotFoundException {
        /*
            r7 = this;
            r0 = 0
            r1 = 0
            android.content.pm.PackageManager r2 = r7.mPackageManager
            if (r2 == 0) goto L53
            android.content.pm.PackageManager r2 = r7.mPackageManager     // Catch: java.lang.Exception -> L3b
            int r3 = android.os.Binder.getCallingUid()     // Catch: java.lang.Exception -> L3b
            java.lang.String r2 = r2.getNameForUid(r3)     // Catch: java.lang.Exception -> L3b
            r1 = r2
            java.lang.String r2 = "android.uid.system:1000"
            boolean r2 = r2.equals(r1)     // Catch: java.lang.Exception -> L3b
            if (r2 == 0) goto L1b
            r0 = 1
            goto L3a
        L1b:
            if (r1 == 0) goto L3a
            android.content.pm.PackageManager r2 = r7.mPackageManager     // Catch: java.lang.Exception -> L3b
            r3 = 0
            android.content.pm.ApplicationInfo r2 = r2.getApplicationInfo(r1, r3)     // Catch: java.lang.Exception -> L3b
            if (r2 == 0) goto L39
            int r4 = r2.flags     // Catch: java.lang.Exception -> L3b
            r5 = 1
            r4 = r4 & r5
            if (r4 != 0) goto L38
            int r4 = r2.flags     // Catch: java.lang.Exception -> L3b
            r4 = r4 & 128(0x80, float:1.794E-43)
            if (r4 != 0) goto L38
            int r4 = r2.uid     // Catch: java.lang.Exception -> L3b
            r6 = 1000(0x3e8, float:1.401E-42)
            if (r4 != r6) goto L39
        L38:
            r3 = r5
        L39:
            r0 = r3
        L3a:
            goto L53
        L3b:
            r2 = move-exception
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = "isSystemApp error, "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r2)
            java.lang.String r3 = r3.toString()
            printService(r3)
        L53:
            if (r0 != 0) goto L6b
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.StringBuilder r2 = r2.append(r1)
            java.lang.String r3 = " try to invoke"
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.String r2 = r2.toString()
            printService(r2)
        L6b:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.isSystemApp():boolean");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:19:0x002e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    protected void dump(java.io.FileDescriptor r6, java.io.PrintWriter r7, java.lang.String[] r8) {
        /*
            r5 = this;
            boolean r0 = com.vivo.services.adaptiveui.AdaptiveUiService.DEBUG_ADAPTIVE_UI_SERVICE
            if (r0 == 0) goto Lb1
            int r0 = android.os.Binder.getCallingUid()     // Catch: java.lang.Exception -> L99
            if (r0 == 0) goto Lb
            return
        Lb:
            r0 = 0
        Lc:
            int r1 = r8.length     // Catch: java.lang.Exception -> L99
            if (r0 >= r1) goto L98
            r1 = r8[r0]     // Catch: java.lang.Exception -> L99
            if (r1 == 0) goto L98
            int r2 = r1.length()     // Catch: java.lang.Exception -> L99
            if (r2 <= 0) goto L98
            r2 = 0
            char r3 = r1.charAt(r2)     // Catch: java.lang.Exception -> L99
            r4 = 45
            if (r3 == r4) goto L24
            goto L98
        L24:
            int r0 = r0 + 1
            int r3 = r1.hashCode()     // Catch: java.lang.Exception -> L99
            r4 = 1
            switch(r3) {
                case -143288322: goto L6b;
                case 636392377: goto L61;
                case 1114423088: goto L57;
                case 1298383627: goto L4d;
                case 1398990229: goto L43;
                case 1655873092: goto L39;
                case 1756299879: goto L2f;
                default: goto L2e;
            }     // Catch: java.lang.Exception -> L99
        L2e:
            goto L75
        L2f:
            java.lang.String r3 = "--removeSettings"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = 6
            goto L76
        L39:
            java.lang.String r3 = "--addSettings"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = 5
            goto L76
        L43:
            java.lang.String r3 = "--disableWebApp"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = 3
            goto L76
        L4d:
            java.lang.String r3 = "--updateConfig"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = 4
            goto L76
        L57:
            java.lang.String r3 = "--enableWebApp"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = 2
            goto L76
        L61:
            java.lang.String r3 = "--disableApp"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = r4
            goto L76
        L6b:
            java.lang.String r3 = "--enableApp"
            boolean r3 = r1.equals(r3)     // Catch: java.lang.Exception -> L99
            if (r3 == 0) goto L2e
            r3 = r2
            goto L76
        L75:
            r3 = -1
        L76:
            switch(r3) {
                case 0: goto L92;
                case 1: goto L8e;
                case 2: goto L8a;
                case 3: goto L86;
                case 4: goto L82;
                case 5: goto L7e;
                case 6: goto L7a;
                default: goto L79;
            }     // Catch: java.lang.Exception -> L99
        L79:
            goto L96
        L7a:
            r5.dumpSettingsInfo(r8, r2)     // Catch: java.lang.Exception -> L99
            goto L96
        L7e:
            r5.dumpSettingsInfo(r8, r4)     // Catch: java.lang.Exception -> L99
            goto L96
        L82:
            r5.updateDebugConfig()     // Catch: java.lang.Exception -> L99
            goto L96
        L86:
            r5.dumpDisableWebApp(r8)     // Catch: java.lang.Exception -> L99
            goto L96
        L8a:
            r5.dumpEnableWebApp(r8)     // Catch: java.lang.Exception -> L99
            goto L96
        L8e:
            r5.dumpDisableApp(r8)     // Catch: java.lang.Exception -> L99
            goto L96
        L92:
            r5.dumpEnableApp(r8)     // Catch: java.lang.Exception -> L99
        L96:
            goto Lc
        L98:
            goto Lb1
        L99:
            r0 = move-exception
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "dump error, "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r0)
            java.lang.String r1 = r1.toString()
            printService(r1)
        Lb1:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.dump(java.io.FileDescriptor, java.io.PrintWriter, java.lang.String[]):void");
    }

    private void dumpEnableApp(String[] args) {
        AppConfig info;
        if (args.length == 2 && !TextUtils.isEmpty(args[1]) && (info = getAdaptiveConfigMap(args[1])) != null) {
            info.hasAdaptiveConfig = true;
            info.hasModifyMetrics = true;
            info.hasModifyMetricsWidth = true;
            info.hasModifyConfig = true;
            addAppConfig(args[1], info);
            updateSettingsState();
            debugService("dumpEnableApp, pkg = " + args[1]);
        }
    }

    private void dumpDisableApp(String[] args) {
        AppConfig info;
        if (args.length == 2 && !TextUtils.isEmpty(args[1]) && (info = getAdaptiveConfigMap(args[1])) != null) {
            info.hasAdaptiveConfig = false;
            addAppConfig(args[1], info);
            updateSettingsState();
            debugService("dumpDisableApp, pkg = " + args[1]);
        }
    }

    private void dumpEnableWebApp(String[] args) {
        AppConfig info;
        if (args.length == 2 && !TextUtils.isEmpty(args[1]) && (info = getAdaptiveConfigMap(args[1])) != null) {
            info.hasAdaptiveConfig = true;
            addAppConfig(args[1], info);
            updateSettingsState();
            debugService("dumpEnableWebApp, pkg = " + args[1]);
        }
    }

    private void dumpDisableWebApp(String[] args) {
        AppConfig info;
        if (args.length == 2 && !TextUtils.isEmpty(args[1]) && (info = getAdaptiveConfigMap(args[1])) != null) {
            info.hasAdaptiveConfig = false;
            addAppConfig(args[1], info);
            updateSettingsState();
            debugService("dumpDisableWebApp, pkg = " + args[1]);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0045  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void dumpSettingsInfo(java.lang.String[] r6, boolean r7) {
        /*
            r5 = this;
            int r0 = r6.length
            r1 = 4
            if (r0 != r1) goto L74
            r0 = 1
            r1 = r6[r0]
            boolean r1 = android.text.TextUtils.isEmpty(r1)
            if (r1 != 0) goto L74
            java.lang.String r1 = "-t"
            r2 = r6[r0]
            boolean r1 = r1.equals(r2)
            if (r1 == 0) goto L74
            r1 = 2
            r2 = r6[r1]
            r3 = 3
            r3 = r6[r3]
            int r4 = r2.hashCode()
            switch(r4) {
                case 108960: goto L3a;
                case 94921639: goto L2f;
                case 1671308008: goto L25;
                default: goto L24;
            }
        L24:
            goto L45
        L25:
            java.lang.String r1 = "disable"
            boolean r1 = r2.equals(r1)
            if (r1 == 0) goto L24
            goto L46
        L2f:
            java.lang.String r0 = "crash"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L24
            r0 = 0
            goto L46
        L3a:
            java.lang.String r0 = "new"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L24
            r0 = r1
            goto L46
        L45:
            r0 = -1
        L46:
            switch(r0) {
                case 0: goto L64;
                case 1: goto L57;
                case 2: goto L4a;
                default: goto L49;
            }
        L49:
            goto L74
        L4a:
            if (r7 == 0) goto L50
            r5.addNewAppList(r3)
            goto L53
        L50:
            r5.removeNewAppList(r3)
        L53:
            r5.saveNewAppList()
            goto L74
        L57:
            if (r7 == 0) goto L5d
            r5.addDisabledList(r3)
            goto L60
        L5d:
            r5.removeDisabledList(r3)
        L60:
            r5.saveDisabledList()
            goto L74
        L64:
            if (r7 == 0) goto L6d
            java.lang.String r0 = "dump"
            r5.addAppCrashList(r3, r0)
            goto L70
        L6d:
            r5.removeCrashList(r3)
        L70:
            r5.saveAppCrashList()
        L74:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.adaptiveui.AdaptiveUiService.dumpSettingsInfo(java.lang.String[], boolean):void");
    }

    public static void printService(String log) {
        VLog.d(TAG, log);
    }

    public static void debugService(String log) {
        if (DEBUG_ADAPTIVE_UI_SERVICE) {
            VLog.d(TAG, log);
        }
    }
}
