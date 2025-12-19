package com.android.server.multilandswin.config;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Slog;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.multilandswin.db.DragRatioSpUtil;
import com.android.server.pm.VivoPmsABUpgradeUtil;
import com.android.server.wm.VivoMultiLandsWindowService;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.multilands.ui.AppFullscreenFloatingConfig;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsConfigManager {
    public static final boolean DEBUG_LOG = true;
    private static final String DEF_TAG = "MultiLandsConfigManager";
    private static final String FUN_NAME = "multi-landscape";
    public static final int INIT_OVERRIDE_ERROR_ARGS = 101;
    public static final int INIT_OVERRIDE_ERROR_NOT_SUPPORT = 104;
    public static final int INIT_OVERRIDE_ERROR_PARSE = 100;
    public static final int INIT_OVERRIDE_ERROR_SYSTEM_NOT_READY = 103;
    public static final int INIT_OVERRIDE_ERROR_VIRTUAL_ONLY = 102;
    public static final int INIT_OVERRIDE_SUCCESS = 0;
    private static VivoMultiLandsConfigManager sInstance;
    private String TAG;
    public int deviceRotation;
    private VivoMultiLandsAppConfigParser mConfigParser;
    private Context mContext;
    private DragRatioSpUtil mDragRatioSpUtil;
    private boolean mIsRtl;
    public VivoMultiLandsWindowService mService;
    private VivoMultiLandsSpecialListManager mSpecialListManager;
    private VivoMultiLandsSysConfigLoader mSysConfigLoader;
    private SystemConfig mSystemConfig;
    private Map<String, VivoMultiLandsLocalConfig> mLocalAppConfigs = new ConcurrentHashMap();
    private Map<String, VivoMultiLandsAppConfig> mAppConfigs = new ConcurrentHashMap();
    private Map<String, Bundle> mOverrideConfigsFromVirtualModule = new ConcurrentHashMap();
    private Map<String, String> mAnalysisMains = new HashMap();
    private int mWxPkStatus = -1;
    private int mWxPkEpCount = 0;
    public int minWidthForVirtualMlands = 0;
    private boolean mIsInitOverrideConfigForVirtual = false;
    private Map<String, LoginStatusConfig> mPkgLoginConfigs = new HashMap();
    private FullScreenFloatingConfigManager mFloatingConfigManager = new FullScreenFloatingConfigManager();

    public VivoMultiLandsConfigManager(Context context, VivoMultiLandsWindowService service) {
        this.TAG = DEF_TAG;
        this.deviceRotation = 0;
        this.mContext = context;
        this.mService = service;
        this.TAG = "MultiLandsConfigManager:" + this.mService.mDisplayID;
        this.mSysConfigLoader = new VivoMultiLandsSysConfigLoader(context, this.mService.isVirtualDevice());
        this.mSysConfigLoader.loadSystemConfig(this);
        checkSystemConfig();
        this.mSysConfigLoader.loadLocalAppListConfig(this);
        this.mConfigParser = new VivoMultiLandsAppConfigParser();
        this.mSpecialListManager = VivoMultiLandsSpecialListManager.getInstance(context);
        if (this.mService.isCarVirtual()) {
            this.deviceRotation = 1;
            this.mIsRtl = true;
        } else {
            this.mIsRtl = TextUtils.getLayoutDirectionFromLocale(Locale.getDefault()) == 1;
        }
        this.mDragRatioSpUtil = new DragRatioSpUtil(this.mContext);
    }

    public void loadOnlineLocalAppList(ContentValuesList onlineLocalAppLists, AbsConfigurationManager configurationManager) {
        if (onlineLocalAppLists != null && onlineLocalAppLists.getValues() != null && onlineLocalAppLists.getValues().size() != 0) {
            this.mSysConfigLoader.loadOnlineLocalAppList(this, onlineLocalAppLists);
        }
    }

    public void onUserSwitch() {
    }

    public void updateSystemBounds() {
        this.mSysConfigLoader.loadSystemConfig(this);
        checkSystemConfig();
    }

    public void updateRtl(boolean isRtl) {
        this.mIsRtl = isRtl;
    }

    public void updateRtlForVirtualDevice(boolean isRtl) {
        this.mIsRtl = isRtl;
    }

    public boolean isRtl() {
        return this.mIsRtl;
    }

    private SystemConfig getSystemConfig(boolean landscape) {
        return this.mSystemConfig;
    }

    public Map<String, Boolean> getMultiLandsApps() {
        final Map<String, Boolean> apps = new HashMap<>();
        this.mAppConfigs.forEach(new BiConsumer() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda2
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                apps.put((String) obj, Boolean.valueOf(((VivoMultiLandsAppConfig) obj2).isEnable()));
            }
        });
        this.mLocalAppConfigs.forEach(new BiConsumer() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                VivoMultiLandsConfigManager.lambda$getMultiLandsApps$1(apps, (String) obj, (VivoMultiLandsLocalConfig) obj2);
            }
        });
        return apps;
    }

    static /* synthetic */ void lambda$getMultiLandsApps$1(Map apps, String pkg, VivoMultiLandsLocalConfig config) {
        if (apps.containsKey(pkg)) {
            return;
        }
        apps.put(pkg, Boolean.valueOf(config.isEnable()));
    }

    public boolean isSupportMainAttachedMode(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return (config == null || config.getMainPages().isEmpty() || TextUtils.isEmpty(config.getAttachedPage())) ? false : true;
    }

    public boolean isMainPage(String packageName, String component) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config != null) {
            return config.isMainPage(component);
        }
        return false;
    }

    public boolean isAttachedPage(String packageName, String component) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return (config == null || config.getAttachedPage() == null || !config.getAttachedPage().equals(component)) ? false : true;
    }

    public boolean hasAnalysisMains(String pkg) {
        return !TextUtils.isEmpty(this.mAnalysisMains.get(pkg));
    }

    public void addAnalysisMains(String pkg, String component) {
        this.mAnalysisMains.put(pkg, component);
    }

    public Map<String, String> getAnalysisMains() {
        return this.mAnalysisMains;
    }

    public boolean isAnalysisMains(String pkg, String component) {
        String cmp = this.mAnalysisMains.get(pkg);
        if (TextUtils.isEmpty(cmp) || TextUtils.isEmpty(component) || !component.equals(cmp)) {
            return false;
        }
        return true;
    }

    public boolean isMainsNeedAnalysis(String packageName) {
        if (this.mService.isPadDevice() && VivoMultiLandsConstants.NEED_USE_LOCAL_APP_CONFIG.contains(packageName)) {
            return isLocalConfigsMainsNeedAnalysis(packageName);
        }
        if (this.mAppConfigs.get(packageName) != null) {
            if (this.mAppConfigs.get(packageName).getMode() != 3) {
                return true;
            }
            return false;
        }
        return isLocalConfigsMainsNeedAnalysis(packageName);
    }

    private boolean isLocalConfigsMainsNeedAnalysis(String packageName) {
        VivoMultiLandsLocalConfig config = this.mLocalAppConfigs.get(packageName);
        return config != null && config.isEnable() && config.getMode() != 3 && config.getMode() > 0 && (config.getLocalMains() == null || config.getLocalMains().isEmpty() || this.mAnalysisMains.get(packageName) == null);
    }

    public boolean isLocalMains(String packageName, String component) {
        VivoMultiLandsLocalConfig lc = this.mLocalAppConfigs.get(packageName);
        if (lc != null && lc.getLocalMains() != null) {
            return lc.isLocalMains(component);
        }
        String analysisMain = this.mAnalysisMains.get(packageName);
        return analysisMain != null && analysisMain.equals(component);
    }

    public Map<String, Boolean> getAppsEnableMap() {
        final HashMap<String, Boolean> map = new HashMap<>();
        this.mAppConfigs.forEach(new BiConsumer() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                map.put((String) obj, Boolean.valueOf(((VivoMultiLandsAppConfig) obj2).isEnable()));
            }
        });
        this.mLocalAppConfigs.forEach(new BiConsumer() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda1
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                VivoMultiLandsConfigManager.lambda$getAppsEnableMap$3(map, (String) obj, (VivoMultiLandsLocalConfig) obj2);
            }
        });
        return map;
    }

    static /* synthetic */ void lambda$getAppsEnableMap$3(HashMap map, String p, VivoMultiLandsLocalConfig config) {
        if (map.keySet().contains(p)) {
            return;
        }
        map.put(p, Boolean.valueOf(config.isEnable()));
    }

    public void onAppEnableChanged(final String packageName, final boolean enable) {
        this.mAppConfigs.computeIfPresent(packageName, new BiFunction() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda4
            @Override // java.util.function.BiFunction
            public final Object apply(Object obj, Object obj2) {
                return this.f$0.lambda$onAppEnableChanged$4(packageName, enable, (String) obj, (VivoMultiLandsAppConfig) obj2);
            }
        });
        this.mLocalAppConfigs.computeIfPresent(packageName, new BiFunction() { // from class: com.android.server.multilandswin.config.VivoMultiLandsConfigManager$$ExternalSyntheticLambda5
            @Override // java.util.function.BiFunction
            public final Object apply(Object obj, Object obj2) {
                return this.f$0.lambda$onAppEnableChanged$5(packageName, enable, (String) obj, (VivoMultiLandsLocalConfig) obj2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ VivoMultiLandsAppConfig lambda$onAppEnableChanged$4(String packageName, boolean enable, String p, VivoMultiLandsAppConfig config) {
        if (config == null) {
            VSlog.e(this.TAG, "onAppEnableChanged: appconfig == null!, packageName : " + packageName);
            return config;
        }
        config.setEnable(enable);
        return config;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ VivoMultiLandsLocalConfig lambda$onAppEnableChanged$5(String packageName, boolean enable, String p, VivoMultiLandsLocalConfig config) {
        if (config == null) {
            VSlog.e(this.TAG, "onAppEnableChanged: localappconfig == null!, packageName : " + packageName);
            return config;
        }
        config.setEnable(enable);
        return config;
    }

    public boolean hasMultiLandsConfig(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return config != null;
    }

    public boolean shouldForbidMlands(String packageName) {
        return "com.tencent.mm".equals(packageName) && this.mService.isVirtualDevice() && !this.mService.isPadVirtual();
    }

    public boolean isPackageEnable(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return (config == null || !config.isEnable() || shouldForbidMlands(packageName)) ? false : true;
    }

    public int getWindowMode(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        if (VivoMultiLandsConstants.SPECIAL_PAIR_PACKAGENAME.contains(packageName)) {
            return 0;
        }
        if (config == null) {
            return -1;
        }
        return config.getMode();
    }

    public boolean isDraggable(String packageName) {
        VivoMultiLandsBaseConfig config;
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        if (this.mService.isInPadMode()) {
            if (isInConfig(VivoMultiLandsSpecialListManager.DRAG_BLACKLIST, packageName)) {
                return false;
            }
            if (this.mService.isVirtualDevice() && isDraggableOverride(packageName) >= 0) {
                return isDraggableOverride(packageName) == 1;
            }
            if (this.mService.isVirtualDevice()) {
                return !"com.dianping.v1".equals(packageName);
            }
            if (isInConfig(VivoMultiLandsSpecialListManager.PAD_MODE_FREE_DRAG_WHITELIST, packageName)) {
                return true;
            }
            if (this.mService.isFoldableDevice() || (config = getConfig(packageName)) == null) {
                return false;
            }
            return config.isDraggable();
        }
        return isInConfig(VivoMultiLandsSpecialListManager.FREE_DRAG_WHITELIST, packageName);
    }

    public boolean isSupportDragToFullscreen(String packageName) {
        if (this.mService.isVirtualDevice() && isSupportDragFullScreenOverride(packageName) >= 0) {
            return isSupportDragFullScreenOverride(packageName) == 1;
        }
        if (this.mService.isInPadMode()) {
            return isInConfig(VivoMultiLandsSpecialListManager.PAD_MODE_DRAG_FULL_LIST, packageName);
        }
        return isInConfig(VivoMultiLandsSpecialListManager.DRAG_FULL_LIST, packageName);
    }

    public boolean isTransitActivity(String packageName, String component) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return config != null && config.isTransitActivity(component);
    }

    public boolean isActivitiesPair(String packageName, String from, String to) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config == null) {
            return false;
        }
        return config.isActivityPair(from, to);
    }

    public boolean isActivityPairFrom(String packageName, String from) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config == null) {
            return false;
        }
        return config.isActivityPairFrom(from);
    }

    public boolean isFullscreenActivity(String packageName, String component) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return config != null && config.isFullScreenActivity(component);
    }

    private boolean isSupportWxMetaData(String packageName) throws PackageManager.NameNotFoundException {
        try {
            ApplicationInfo appInfo = this.mContext.getPackageManager().getApplicationInfo(packageName, 128);
            if (appInfo.metaData == null) {
                this.mWxPkStatus = -1;
                this.mWxPkEpCount++;
                Slog.e(this.TAG, "isSupportMultiResume: appInfo.metaData == null!, Exception count:" + this.mWxPkEpCount);
            } else {
                if (appInfo.metaData.getBoolean("VivoMultiSupport", false)) {
                    this.mWxPkStatus = 1;
                    return true;
                }
                this.mWxPkStatus = 0;
            }
        } catch (PackageManager.NameNotFoundException e) {
            Slog.e(this.TAG, "isSupportMultiResume:start package, but pms can not found ApplicationInfo!");
            this.mWxPkStatus = -1;
        }
        return false;
    }

    public boolean isSupportAppTaskSplitScreen(String packageName) {
        VivoMultiLandsAppConfig config;
        return ("com.ss.android.lark".equals(packageName) || "com.tsingzone.questionbank".equals(packageName) || (config = getAppConfig(packageName)) == null || !config.isSupportAppTaskSplitScreen()) ? false : true;
    }

    public boolean isRelaunchWhenResizing(String packageName) {
        if ("com.MobileTicket".equals(packageName)) {
            return false;
        }
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return (config != null && config.isRelaunchingForResizing()) || VivoMultiLandsConstants.FORCE_RELAUNCHING_WHEN_TOGGLE.contains(packageName);
    }

    public boolean isVideoAutoFullscreen(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return config != null && config.isVideoAutoFullscreen();
    }

    public boolean isNeedRelaunch(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return config != null && config.isNeedRelaunch();
    }

    public List<String> getMainPages(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config != null) {
            return config.getMainPages();
        }
        return null;
    }

    public String getAttachedPage(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config != null) {
            return config.getAttachedPage();
        }
        return null;
    }

    public void replaceAttachPage(String pkgName, String attachPage, Bundle bundle) {
        VivoMultiLandsAppConfig config = getAppConfig(pkgName);
        if (config != null) {
            config.replaceAttachPage(attachPage, bundle);
        }
    }

    public Bundle getAttachedBundle(String pkgName) {
        VivoMultiLandsAppConfig config = getAppConfig(pkgName);
        if (config != null) {
            return config.getAttachedBundle();
        }
        return null;
    }

    public boolean isScaled(String packageName) {
        if (this.mService.isFoldableDevice() || this.mService.isVirtualDevice() || isSupportAppTaskSplitScreen(packageName) || isDraggable(packageName)) {
            return false;
        }
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return (PivotConstant.PKG_TAOBAO.equals(packageName) || config == null || !config.isScaled()) ? false : true;
    }

    public boolean isShowStatusBar(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        return config != null && config.isStatusBarVisible();
    }

    public boolean isDoubleResume(String packageName) {
        VivoMultiLandsBaseConfig config = getConfig(packageName);
        return config != null && config.isDoubleResume();
    }

    public int getBackgroundDimColor(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config != null) {
            return config.getBackgroundDimColor();
        }
        if (this.mService.isVirtualDevice()) {
            return VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR_VIRTUAL;
        }
        return VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
    }

    public int getBackgroundLineColor(String packageName) {
        VivoMultiLandsAppConfig config = getAppConfig(packageName);
        if (config != null) {
            return config.getBackgroundLineColor();
        }
        return VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
    }

    public void forEachConfig(BiConsumer<String, VivoMultiLandsBaseConfig> c) {
        this.mAppConfigs.forEach(c);
        this.mLocalAppConfigs.forEach(c);
    }

    public Set<String> packageKeySet() {
        return this.mAppConfigs.keySet();
    }

    public Map<String, VivoMultiLandsAppConfig> getAppConfigs() {
        return this.mAppConfigs;
    }

    public synchronized VivoMultiLandsBaseConfig getConfig(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return null;
        }
        if (this.mService.isPadDevice() && VivoMultiLandsConstants.NEED_USE_LOCAL_APP_CONFIG.contains(packageName)) {
            return this.mLocalAppConfigs.get(packageName);
        }
        VivoMultiLandsBaseConfig config = this.mAppConfigs.get(packageName);
        if (config == null) {
            config = this.mLocalAppConfigs.get(packageName);
        }
        return config;
    }

    public synchronized VivoMultiLandsAppConfig getAppConfig(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return null;
        }
        if ("com.tencent.mm".equals(packageName)) {
            if (this.mWxPkStatus == -1 && !isSupportWxMetaData(packageName)) {
                return null;
            }
            if (this.mWxPkStatus == 0) {
                return null;
            }
        }
        return this.mAppConfigs.get(packageName);
    }

    public void loadAllAppConfig() {
        int mode;
        VSlog.d(this.TAG, "loadAllClientConfig start");
        ContentResolver resolver = this.mContext.getContentResolver();
        Cursor cursor = null;
        try {
            try {
                Cursor cursor2 = resolver.query(VivoMultiLandsConstants.CLIENT_URI, new String[]{"name", VivoMultiLandsConstants.CLIENT_CONFIG, VivoMultiLandsConstants.CLIENT_ENABLE}, "fun=?", new String[]{FUN_NAME}, null);
                this.mAppConfigs.clear();
                while (true) {
                    if (cursor2 == null || !cursor2.moveToNext()) {
                        break;
                    }
                    String name = cursor2.getString(cursor2.getColumnIndex("name"));
                    String content = cursor2.getString(cursor2.getColumnIndex(VivoMultiLandsConstants.CLIENT_CONFIG));
                    int enable = cursor2.getInt(cursor2.getColumnIndex(VivoMultiLandsConstants.CLIENT_ENABLE));
                    if (this.mService.isVirtualDevice()) {
                        enable = 1;
                    }
                    VivoMultiLandsAppConfig config = this.mConfigParser.parseAppConfig(name, enable == 1, content, this.mService.isVirtualDevice());
                    if (config != null) {
                        if (this.mService.isVirtualDevice() && isDraggableOverride(config.getPackageName()) >= 0) {
                            config.isDraggable = isDraggableOverride(config.getPackageName()) == 1;
                        }
                        if (this.mService.isVirtualDevice() && (mode = getOverrideMode(config.getPackageName())) != -1) {
                            config.mode = mode;
                        }
                        this.mAppConfigs.put(name, config);
                    }
                }
                if (this.mService.isVirtualDevice()) {
                    disableAppsNotInLocalForVirtual();
                }
                if (this.mService.isVirtualDevice()) {
                    cursor = resolver.query(VivoMultiLandsConstants.MULTILANDS_APPSCONFIGS_URI_VIRTUAL, null, null, null, null);
                } else {
                    cursor = resolver.query(VivoMultiLandsConstants.MULTILANDS_APPSCONFIGS_URI, null, null, null, null);
                }
                while (cursor != null) {
                    if (!cursor.moveToNext()) {
                        break;
                    }
                    String pkg = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                    boolean enable2 = cursor.getInt(cursor.getColumnIndex(VivoMultiLandsConstants.CLIENT_ENABLE)) == 1;
                    if (pkg != null) {
                        onAppEnableChanged(pkg, enable2);
                    }
                }
            } catch (Exception e) {
                VSlog.e(this.TAG, "loadAllClientConfig fail", e);
                if (cursor != null) {
                }
            }
            if (cursor != null) {
                cursor.close();
            }
            dumpConfigs();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            dumpConfigs();
            throw th;
        }
    }

    public void addAppConfig(String name) {
        int mode;
        VSlog.d(this.TAG, "addClientConfig: " + name);
        if (TextUtils.isEmpty(name)) {
            return;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(VivoMultiLandsConstants.CLIENT_URI, new String[]{VivoMultiLandsConstants.CLIENT_CONFIG, VivoMultiLandsConstants.CLIENT_ENABLE}, "name='" + name + "' and " + VivoMultiLandsConstants.CLIENT_FUN + "=?", new String[]{FUN_NAME}, null);
                while (cursor.moveToNext()) {
                    String content = cursor.getString(cursor.getColumnIndex(VivoMultiLandsConstants.CLIENT_CONFIG));
                    int enable = cursor.getInt(cursor.getColumnIndex(VivoMultiLandsConstants.CLIENT_ENABLE));
                    if (this.mService.isVirtualDevice()) {
                        enable = 1;
                    }
                    VivoMultiLandsAppConfigParser vivoMultiLandsAppConfigParser = this.mConfigParser;
                    boolean z = true;
                    if (enable != 1) {
                        z = false;
                    }
                    VivoMultiLandsAppConfig config = vivoMultiLandsAppConfigParser.parseAppConfig(name, z, content, this.mService.isVirtualDevice());
                    if (config != null) {
                        addAppConfig(config);
                        if (this.mService.isVirtualDevice() && (mode = getOverrideMode(config.getPackageName())) != -1) {
                            config.mode = mode;
                        }
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VSlog.e(this.TAG, "addAppConfig fail", e);
                if (cursor == null) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            throw th;
        }
    }

    private void addAppConfig(VivoMultiLandsAppConfig config) {
        if (config == null) {
            return;
        }
        VivoMultiLandsAppConfig remove = this.mAppConfigs.remove(config.getPackageName());
        if (remove != null) {
            config.setEnable(remove.enable);
        }
        this.mAppConfigs.put(config.getPackageName(), config);
        if ("com.tencent.mm".equals(config.getPackageName()) && isSupportWxMetaData(config.getPackageName())) {
            this.mWxPkStatus = 1;
        }
        dumpConfig(config);
    }

    public void removeAppConfig(String packageName) {
        VivoMultiLandsLocalConfig localConfig;
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        if (isVHidden(packageName)) {
            VSlog.d(this.TAG, "not remove multi-lands config for triggered by v-hidden ,pkg = : " + packageName);
            return;
        }
        this.mAppConfigs.remove(packageName);
        if (this.mService.isPadDevice() && (localConfig = this.mLocalAppConfigs.get(packageName)) != null) {
            localConfig.resetEnableToDefault();
        }
        VSlog.d(this.TAG, "removeClientConfig: " + packageName);
    }

    public float getDefaultGravityRatio(String pkgName) {
        Map<String, String> gravities;
        String[] ratio;
        if (this.mService.isVirtualDevice() && "com.tencent.qqmusic".equals(pkgName)) {
            return 0.6666667f;
        }
        VivoMultiLandsAppConfig config = getAppConfig(pkgName);
        if (config == null || (gravities = config.getWindowsGravity()) == null) {
            return 0.5f;
        }
        String deviceType = null;
        if (this.mService.isInPadMode()) {
            deviceType = VivoMultiLandsBaseConfig.DEVICE_TYPE_TABLE;
        } else if (this.mService.isFoldableDevice()) {
            deviceType = VivoMultiLandsBaseConfig.DEVICE_TYPE_FOLD;
        }
        if (TextUtils.isEmpty(deviceType)) {
            return 0.5f;
        }
        String gravity = gravities.get(deviceType);
        if (TextUtils.isEmpty(gravity) || (ratio = gravity.split("\\|")) == null || ratio.length != 2) {
            return 0.5f;
        }
        float rationL = 0.0f;
        float rationR = 0.0f;
        try {
            rationL = Integer.valueOf(ratio[0]).intValue();
            rationR = Integer.valueOf(ratio[1]).intValue();
        } catch (Exception e) {
            VSlog.w(this.TAG, "parser s 2 i fail.", e);
        }
        if (rationL <= 0.0f || rationR <= 0.0f) {
            return 0.5f;
        }
        return rationL / (rationL + rationR);
    }

    public SystemConfig getSystemConfig() {
        return this.mSystemConfig;
    }

    private void dumpConfig(VivoMultiLandsBaseConfig config) {
        VSlog.i(this.TAG, "dump config data: " + config.getPackageName() + "\n" + config.toString());
    }

    private void dumpConfigs() {
        StringBuilder builder = new StringBuilder();
        builder.append("dump config data: \n");
        for (VivoMultiLandsAppConfig config : this.mAppConfigs.values()) {
            builder.append(config.toString());
            builder.append("\n");
        }
        VSlog.i(this.TAG, builder.toString());
    }

    public void addLocalAppConfig(VivoMultiLandsLocalConfig config) {
        this.mLocalAppConfigs.put(config.getPackageName(), config);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public synchronized void updateLocalAppConfigByOnline(VivoMultiLandsLocalConfig config, String attr) {
        char c;
        switch (attr.hashCode()) {
            case -1335458389:
                if (attr.equals("delete")) {
                    c = 2;
                    break;
                }
                c = 65535;
                break;
            case -838846263:
                if (attr.equals(VivoPmsABUpgradeUtil.INSTRUCTIONS_UPDATE)) {
                    c = 1;
                    break;
                }
                c = 65535;
                break;
            case 96417:
                if (!attr.equals("add")) {
                    c = 65535;
                    break;
                } else {
                    c = 0;
                    break;
                }
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
            case 1:
                this.mLocalAppConfigs.put(config.getPackageName(), config);
                break;
            case 2:
                this.mLocalAppConfigs.remove(config.getPackageName());
                break;
        }
    }

    public void setSystemConfig(SystemConfig config) {
        this.mSystemConfig = config;
        VSlog.d(this.TAG, "setSystemConfig: SystemConfig: " + this.mSystemConfig);
    }

    private void checkSystemConfig() {
        if (this.mSystemConfig == null) {
            this.mSystemConfig = new SystemConfig(0, 0, 0, 0, 6, true);
        }
    }

    public int getLeftPadding() {
        if (this.mSystemConfig != null) {
            return this.mSystemConfig.mLeftPadding;
        }
        return 0;
    }

    public int getRightPadding() {
        if (this.mSystemConfig != null) {
            return this.mSystemConfig.mRightPadding;
        }
        return 0;
    }

    public int getDragMiddlePadding() {
        if (this.mSystemConfig != null) {
            return this.mSystemConfig.getDragMiddlePadding();
        }
        return 4;
    }

    public int getMiddlePadding() {
        if (this.mSystemConfig != null) {
            return this.mSystemConfig.mMidPadding;
        }
        return 12;
    }

    public int dp2px(float dp) {
        return (int) Math.ceil(this.mContext.getResources().getDisplayMetrics().density * dp);
    }

    public float getCornerRadius() {
        return dp2px(7.5f);
    }

    public static class SystemConfig {
        public int mBottomPadding;
        boolean mFunSwitch;
        public int mLeftPadding;
        public int mMidPadding;
        public int mRightPadding;
        public int mTopPadding;

        public SystemConfig(int leftPadding, int topPadding, int rightPadding, int bottomPadding, int midPadding, boolean funSwitch) {
            this.mLeftPadding = leftPadding;
            this.mTopPadding = topPadding;
            this.mRightPadding = rightPadding;
            this.mBottomPadding = bottomPadding;
            this.mMidPadding = midPadding;
            this.mFunSwitch = funSwitch;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getDragMiddlePadding() {
            return 4;
        }

        public String toString() {
            return "SystemConfig:\n\tlp=" + this.mLeftPadding + ", tp=" + this.mTopPadding + ", rp=" + this.mRightPadding + ", bp=" + this.mBottomPadding + ", oldmp=" + this.mMidPadding + ", newmp=" + getDragMiddlePadding() + ", fs=" + this.mFunSwitch + "\n";
        }
    }

    public static class LoginStatusConfig {
        private int mStatus;

        public int getStatus() {
            return this.mStatus;
        }

        public void setStatus(int status) {
            this.mStatus = status;
        }
    }

    public void setLoginStatus(String pkg, int status) {
        VSlog.i(this.TAG, "setLoginStatus : status " + status + " pkg " + pkg);
        if (status == 1 || status == 2) {
            LoginStatusConfig config = this.mPkgLoginConfigs.get(pkg);
            if (config != null) {
                config.setStatus(status);
                return;
            }
            LoginStatusConfig newconfig = new LoginStatusConfig();
            newconfig.setStatus(status);
            this.mPkgLoginConfigs.put(pkg, newconfig);
        }
    }

    public void removeReportLoginStatus(String pkg) {
        if (!TextUtils.isEmpty(pkg) && this.mPkgLoginConfigs.containsKey(pkg)) {
            this.mPkgLoginConfigs.remove(pkg);
            VSlog.i(this.TAG, "remove status pkg " + pkg);
        }
    }

    public boolean isInLoginStatus(String pkg) {
        LoginStatusConfig config;
        return !TextUtils.isEmpty(pkg) && this.mPkgLoginConfigs.containsKey(pkg) && (config = this.mPkgLoginConfigs.get(pkg)) != null && config.getStatus() == 1;
    }

    public boolean isNeedStartByNewTaskActivity(String pkg, String curActivity) {
        VivoMultiLandsAppConfig config = getAppConfig(pkg);
        return config != null && config.isNeedStartByNewTaskActivity(curActivity);
    }

    public boolean isNeedDestroyWhenReplaceOnRight(String pkg, String curActivity) {
        VivoMultiLandsAppConfig config = getAppConfig(pkg);
        return config != null && config.isNeedDestroyWhenReplaceOnRight(curActivity);
    }

    public void saveVivoMultiLandsAppEnableForVirtual(String str, boolean z) {
        ContentResolver contentResolver = this.mContext.getContentResolver();
        ContentValues contentValues = new ContentValues();
        contentValues.clear();
        contentValues.put("name", str);
        contentValues.put(VivoMultiLandsConstants.CLIENT_ENABLE, Integer.valueOf(z ? 1 : 0));
        try {
            int iUpdate = contentResolver.update(VivoMultiLandsConstants.MULTILANDS_APPSCONFIGS_URI_VIRTUAL, contentValues, "name = ?", new String[]{str});
            VSlog.i(this.TAG, "saveVivoMultiLandsAppEnableForVirtual num = " + iUpdate);
            if (iUpdate <= 0) {
                contentResolver.insert(VivoMultiLandsConstants.MULTILANDS_APPSCONFIGS_URI_VIRTUAL, contentValues);
            }
        } catch (Exception e) {
            VSlog.w(this.TAG, "saveVivoMultiLandsAppEnableForVirtual fail", e);
        }
    }

    public int initOverrideConfigsFromVirtualModule(Map<String, Bundle> overrideConfig, String localAppListString) {
        Bundle specBundle;
        if (!this.mService.isVirtualDevice()) {
            return 102;
        }
        if (overrideConfig != null && (specBundle = overrideConfig.get("spec")) != null) {
            this.minWidthForVirtualMlands = specBundle.getInt("minWidthForVirtualMlands", -1);
            VSlog.d(this.TAG, "initOverrideConfigsFromVirtualModule, minWidthForVirtualMlands" + this.minWidthForVirtualMlands);
        }
        if (overrideConfig == null || TextUtils.isEmpty(localAppListString)) {
            return 101;
        }
        VSlog.d(this.TAG, "initOverrideConfigsFromVirtualModule,overrideConfig=" + overrideConfig + ", localAppListString=" + localAppListString);
        Map<String, VivoMultiLandsLocalConfig> newLocal = new ConcurrentHashMap<>();
        boolean success = this.mSysConfigLoader.loadLocalAppListFromOverrideString(this, localAppListString, newLocal);
        if (success) {
            for (Map.Entry<String, VivoMultiLandsLocalConfig> entry : newLocal.entrySet()) {
                String key = entry.getKey();
                VivoMultiLandsLocalConfig value = entry.getValue();
                if (this.mLocalAppConfigs.get(key) != null) {
                    value.setEnable(this.mLocalAppConfigs.get(key).enable);
                }
            }
            this.mLocalAppConfigs.clear();
            this.mLocalAppConfigs.putAll(newLocal);
            disableAppsNotInLocalForVirtual();
            this.mOverrideConfigsFromVirtualModule.clear();
            this.mOverrideConfigsFromVirtualModule.putAll(overrideConfig);
            overrideConfigsForVirtual();
            this.mIsInitOverrideConfigForVirtual = true;
            return 0;
        }
        VSlog.d(this.TAG, "initOverrideConfigsFromVirtualModule, parse override config failed!");
        return 100;
    }

    private void disableAppsNotInLocalForVirtual() {
        if (!this.mIsInitOverrideConfigForVirtual) {
            return;
        }
        for (Map.Entry<String, VivoMultiLandsAppConfig> entry : this.mAppConfigs.entrySet()) {
            String key = entry.getKey();
            VivoMultiLandsAppConfig value = entry.getValue();
            if (this.mLocalAppConfigs.get(key) == null) {
                value.setEnable(false);
                VSlog.d(this.TAG, "App is not on the local whitelist." + key);
            }
        }
    }

    private void overrideConfigsForVirtual() {
        for (Map.Entry<String, Bundle> entry : this.mOverrideConfigsFromVirtualModule.entrySet()) {
            String pkgName = entry.getKey();
            Bundle overrideForPkg = entry.getValue();
            if (!TextUtils.isEmpty(pkgName) && overrideForPkg != null && !overrideForPkg.isEmpty()) {
                Set<String> overrideKeySet = overrideForPkg.keySet();
                if (overrideKeySet != null && overrideKeySet.contains(VivoMultiLandsConstants.DRAGGABLE)) {
                    boolean draggable = overrideForPkg.getBoolean(VivoMultiLandsConstants.DRAGGABLE, false);
                    VSlog.d(this.TAG, "overrideConfigsForVirtual, pkgName=" + pkgName + ", draggable=" + draggable);
                    if (this.mAppConfigs.get(pkgName) != null) {
                        this.mAppConfigs.get(pkgName).isDraggable = draggable;
                    } else if (this.mLocalAppConfigs.get(pkgName) != null) {
                        this.mLocalAppConfigs.get(pkgName).isDraggable = draggable;
                    }
                }
                if (overrideKeySet != null) {
                    overrideKeySet.contains("supportDragFullScreen");
                }
                if (overrideKeySet != null && overrideKeySet.contains("mode")) {
                    int mode = overrideForPkg.getInt("mode", 1);
                    VSlog.d(this.TAG, "overrideConfigsForVirtual, pkgName=" + pkgName + ", mode=" + mode);
                    if (this.mAppConfigs.get(pkgName) != null) {
                        this.mAppConfigs.get(pkgName).mode = mode;
                    } else if (this.mLocalAppConfigs.get(pkgName) != null) {
                        this.mLocalAppConfigs.get(pkgName).mode = mode;
                    }
                }
            }
        }
    }

    public int isDraggableOverride(String str) {
        Bundle bundle;
        Set<String> setKeySet;
        if (TextUtils.isEmpty(str) || (bundle = this.mOverrideConfigsFromVirtualModule.get(str)) == null || bundle.isEmpty() || (setKeySet = bundle.keySet()) == null || !setKeySet.contains(VivoMultiLandsConstants.DRAGGABLE)) {
            return -1;
        }
        return bundle.getBoolean(VivoMultiLandsConstants.DRAGGABLE, false) ? 1 : 0;
    }

    public int getOverrideMode(String packageName) {
        Bundle overrideConfig;
        Set<String> overrideKeySet;
        if (TextUtils.isEmpty(packageName) || (overrideConfig = this.mOverrideConfigsFromVirtualModule.get(packageName)) == null || overrideConfig.isEmpty() || (overrideKeySet = overrideConfig.keySet()) == null || !overrideKeySet.contains("mode")) {
            return -1;
        }
        return overrideConfig.getInt("mode", -1);
    }

    public int isSupportDragFullScreenOverride(String str) {
        Bundle bundle;
        Set<String> setKeySet;
        if (TextUtils.isEmpty(str) || (bundle = this.mOverrideConfigsFromVirtualModule.get(str)) == null || bundle.isEmpty() || (setKeySet = bundle.keySet()) == null || !setKeySet.contains("supportDragFullScreen")) {
            return -1;
        }
        return bundle.getBoolean("supportDragFullScreen", false) ? 1 : 0;
    }

    public void dump(PrintWriter pw, String pkg) {
        String mains;
        String mains2;
        if ("all".equals(pkg)) {
            pw.println("multi-lands app count : " + this.mAppConfigs.size());
            for (Map.Entry entry : this.mAppConfigs.entrySet()) {
                VivoMultiLandsAppConfig config = entry.getValue();
                pw.println("    " + config.getPackageName() + "===>isDraggable=" + config.isDraggable() + ",inDragWhiteList=" + isInConfig(VivoMultiLandsSpecialListManager.FREE_DRAG_WHITELIST, config.getPackageName()));
            }
            pw.println("local multi-lands app count : " + this.mLocalAppConfigs.size());
            for (Map.Entry entry2 : this.mLocalAppConfigs.entrySet()) {
                VivoMultiLandsLocalConfig config2 = entry2.getValue();
                pw.println("    " + config2.getPackageName() + "===>isDraggable=" + config2.isDraggable() + ",inDragWhiteList=" + isInConfig(VivoMultiLandsSpecialListManager.FREE_DRAG_WHITELIST, config2.getPackageName()));
            }
            for (Map.Entry<String, Bundle> entry3 : this.mOverrideConfigsFromVirtualModule.entrySet()) {
                String pkgName = entry3.getKey();
                pw.println("    " + pkgName + "===>isDraggableOverride=" + isDraggableOverride(pkgName) + ", ===>supportDragFullScreen=" + isSupportDragFullScreenOverride(pkgName));
            }
            return;
        }
        VivoMultiLandsBaseConfig config3 = this.mAppConfigs.get(pkg);
        if (config3 == null) {
            config3 = this.mLocalAppConfigs.get(pkg);
        }
        if (config3 == null) {
            pw.println("package: " + pkg + " is not in multi-lands list");
        } else {
            pw.println("package: " + pkg);
            pw.println("type=" + config3.getClass().getSimpleName());
            pw.println("windowMode=" + config3.getMode());
            pw.println(config3);
            if (config3.getType() == 1) {
                List<String> mainsList = ((VivoMultiLandsLocalConfig) config3).getLocalMains();
                if (mainsList != null) {
                    mains2 = mainsList.toString();
                } else {
                    mains2 = "AnalysisMain{" + this.mAnalysisMains.get(pkg) + "}";
                }
                pw.println("mains=" + mains2);
            } else if (config3.getType() == 2) {
                VivoMultiLandsBaseConfig localconfig = this.mLocalAppConfigs.get(pkg);
                List<String> mainsList2 = localconfig != null ? ((VivoMultiLandsLocalConfig) localconfig).getLocalMains() : null;
                if (mainsList2 != null) {
                    mains = mainsList2.toString();
                } else {
                    mains = "AnalysisMain{" + this.mAnalysisMains.get(pkg) + "}";
                }
                pw.println("mains=" + mains);
            }
        }
        pw.println(this.mSystemConfig);
    }

    private boolean isVHidden(String pkg) {
        int state = this.mContext.getPackageManager().getVHiddenApplicaiton(pkg);
        return state == 2;
    }

    public FullScreenFloatingConfigManager getFloatingManager() {
        return this.mFloatingConfigManager;
    }

    public static class FullScreenFloatingConfigManager {
        HashMap<String, AppFullscreenFloatingConfig> configMap = new HashMap<>();

        public static String genKey(int taskId, String packageName, int userId, int displayId) {
            return taskId + VivoWmsFoldUiUtil.COLON_SEPARATOR + packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + userId + VivoWmsFoldUiUtil.COLON_SEPARATOR + displayId;
        }

        public static AppFullscreenFloatingConfig createNewConfig(int taskId, String packageName, int userId, int displayId) {
            return new AppFullscreenFloatingConfig(taskId, packageName, userId, displayId);
        }

        public void addNewConfig(AppFullscreenFloatingConfig config) {
            if (config == null) {
                return;
            }
            this.configMap.put(config.getKey(), config);
            VSlog.d(VivoMultiLandsConfigManager.DEF_TAG, "Floating addNewConfig: " + config);
        }

        private void removeConfig(String key) {
            AppFullscreenFloatingConfig removed = this.configMap.remove(key);
            VSlog.d(VivoMultiLandsConfigManager.DEF_TAG, "Floating removeConfig: key=" + key + ", removed=" + removed);
        }

        public void updateConfigData(String key, boolean isPrimaryMax, float distanceRatio) {
            AppFullscreenFloatingConfig config = getConfig(key);
            if (config != null) {
                config.updateConfig(isPrimaryMax, distanceRatio);
            }
        }

        public AppFullscreenFloatingConfig getConfig(String key) {
            return this.configMap.get(key);
        }

        public void onTaskDisplayIdChanged(String oldKey) {
            if (TextUtils.isEmpty(oldKey)) {
                return;
            }
            removeConfig(oldKey);
        }

        public void onTaskRemovedOrEmpty(String oldKey) {
            if (TextUtils.isEmpty(oldKey)) {
                return;
            }
            removeConfig(oldKey);
        }

        public void onBackToMultiLands(String oldKey) {
            removeConfig(oldKey);
        }
    }

    private String genAppPlBoundsConfigKey(String pkg, int userId) {
        String displayName = "";
        if (this.mService.isVirtualDevice()) {
            displayName = VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mService.mDisplayName;
        }
        return pkg + VivoWmsFoldUiUtil.COLON_SEPARATOR + userId + displayName;
    }

    public void removeAppPlBoundsConfigMap(String packageName, int userId) {
        String key = genAppPlBoundsConfigKey(packageName, userId);
        this.mDragRatioSpUtil.removeRatioRecord(key);
    }

    public boolean isInConfig(String key, String packageName) {
        if (this.mSpecialListManager == null) {
            return false;
        }
        return this.mSpecialListManager.isInConfig(key, packageName);
    }

    public DragRatioSpUtil getDragRatioSpUtil() {
        return this.mDragRatioSpUtil;
    }
}
