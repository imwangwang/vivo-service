package com.vivo.services.nightmode;

import android.app.ActivityManager;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.FtDeviceInfo;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.accessibilityenhance.IActivityObserverCompat;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.app.configuration.RawFileContent;
import vivo.app.nightmode.INightModeAppConfigChangeCallback;
import vivo.app.nightmode.IVivoNightModeManager;
import vivo.app.nightmode.NightModeUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNightModeService extends IVivoNightModeManager.Stub {
    private static final int NIGHT_MODE_GREY_VALUE_DONT_RECTIFIED = 2;
    private static final int NIGHT_MODE_GREY_VALUE_INIT = 0;
    private static final int NIGHT_MODE_GREY_VALUE_NEED_RECTIFIED = 1;
    private static final String NIGHT_MODE_LIST_PATH = "data/bbkcore/night_mode_list_2.0.xml";
    private static final String SETTINGS_DISABLED_THIRD_APP = "vivo_nightmode_disabled_thirdapp";
    private static final String SETTINGS_KEY_GREY_VALUE_RECTIFIED = "vivo_nightmode_grey_rectified";
    private static final String STR_NIGHT_MODE_WEBVIEW_WHITELIST = "night_mode_webview_whitelists";
    private static final String STR_NIGHT_MODE_WHITELIST = "night_mode_whitelists";
    private static final String STR_ONLINE_NIGHT_CSS = "data/bbkcore/night_mode_css.xml";
    private static final int VERSION_EQUAL = 0;
    private static final int VERSION_LARGER = 1;
    private static final int VERSION_SMALLER = -1;
    private Context mContext;
    private Handler mHandler;
    private PackageManager mPm;
    private static final String productName = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
    private static final boolean isPad = "tablet".equals(FtDeviceInfo.getDeviceType());
    private static HashSet<String> mWebViewSets = new HashSet<>();
    private static final int PANEL_GREY_LIMIT = SystemProperties.getInt("persist.vivo.phone.panel_gray_limit", 0);
    private static int nightModeGreyRectifyLevel = 99;
    private static float nightModeRectifiedOffsetLightest = NightModeUtils.INVERT_MATRIX_OFFSET_LIGHTEST;
    private static final boolean zeroGrayed = SystemProperties.getBoolean("persist.vivo.phone.zero_gray", false);
    private static boolean isRectifyGreyValueFinished = zeroGrayed;
    private static ArrayList<String> DONT_IN_SHOW_PACKAGE_LIST = new ArrayList<>();
    private final String TAG = "VivoNightModeService";
    private final boolean DEBUG = SystemProperties.getBoolean("persist.sys.debug.nightmode", false);
    private boolean mNightModeSwitchLocked = false;
    private boolean firstChangeMode = true;
    private ArrayList<String> mDisablePackages = new ArrayList<>();
    private ArrayMap<String, VivoNightModeState> mNightModeStates = new ArrayMap<>();
    private String mResumedActivityName = null;
    private String mResumedPkgName = null;
    private String FEATURE_OVER_SEAS = null;
    private ArrayMap<String, Boolean> mIsSystemPkgMap = new ArrayMap<>();
    private ArrayList<String> mInstalledPkgList = new ArrayList<>();
    IActivityObserverCompat mActivityObserver = new IActivityObserverCompat.Stub() { // from class: com.vivo.services.nightmode.VivoNightModeService.1
        public void activityResumed(int pid, int uid, ComponentName componentName) throws RemoteException {
            if (componentName != null) {
                VivoNightModeService.this.mResumedActivityName = componentName.getClassName();
                VivoNightModeService.this.mResumedPkgName = componentName.getPackageName();
            }
        }

        public void activityPaused(int pid, int uid, ComponentName componentName) throws RemoteException {
        }
    };
    private ArrayMap<String, NightModeFilter> mNightModeFilter = new ArrayMap<>();
    private ArraySet<ComponentName> mNightModeWhiteActivity = new ArraySet<>();
    private ArraySet<String> mNightModeForceAppEnabled = new ArraySet<>();
    private VivoFrameworkFactory mVivoFrameworkFactory = null;
    private AbsConfigurationManager mConfigurationManager = null;
    private ContentValuesList mNightModeWhiteLists = null;
    private ContentValuesList mNightModeWebViewWhiteLists = null;
    private ConfigurationObserver mNightModeWhiteListsObserver = new AnonymousClass3();
    private ConfigurationObserver mNightModeWebViewWhiteListsObserver = new AnonymousClass4();
    private Map<String, Boolean> mThirdAppMap = new ArrayMap();
    private ArraySet<String> mDisabledThirdAppSet = new ArraySet<>();
    private final RemoteCallbackList<INightModeAppConfigChangeCallback> mConfigChangeListener = new RemoteCallbackList<>();
    private String mDisabledThirdAppString = null;
    private int mCurSystemUid = 0;
    private RawFileContent mRawNightCss = null;
    private String mRawNightCssString = null;
    private AbsConfigurationManager configMgr = null;
    private ConfigurationObserver mRawNightCssStringObserver = new AnonymousClass5();
    private List<String> sDbNameForMultiLand = Arrays.asList("wechat_dark_mode_status", "kiwi_dark_mode_status", "rimet_dark_mode_status");
    private HandlerThread mHandlerThread = new HandlerThread("VivoNightModeService", 10);

    public VivoNightModeService(Context context) {
        this.mContext = context;
        this.mPm = this.mContext.getPackageManager();
        this.mHandlerThread.start();
        this.mHandler = new MyHandler(this.mHandlerThread.getLooper());
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.nightmode.VivoNightModeService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() throws Resources.NotFoundException, NumberFormatException {
                this.f$0.lambda$new$0();
            }
        });
        lambda$registerActivityObserver$1(context);
        if (!zeroGrayed) {
            shouldLimitGreyValue();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() throws Resources.NotFoundException, NumberFormatException {
        registerBroadcastReceivers();
        initUnifiedConfigs();
        readStateForUser();
        initNightCssConfigs();
        initThirdAppInfo();
        initInstalledPkgInfo();
    }

    /* renamed from: registerActivityObserver, reason: merged with bridge method [inline-methods] */
    public void lambda$registerActivityObserver$1(final Context mContext) {
        try {
            ActivityManager.getService().registerActivityObserverCompat(this.mActivityObserver);
        } catch (Exception e) {
            VLog.d("VivoNightModeService", "Failure regiester observer", e);
            this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.nightmode.VivoNightModeService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerActivityObserver$1(mContext);
                }
            }, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        String opt;
        boolean dump_enable_package = false;
        boolean dump_disable_package = false;
        boolean enable_web = false;
        boolean disable_web = false;
        int opti = 0;
        while (opti < args.length && (opt = args[opti]) != null && opt.length() > 0 && opt.charAt(0) == '-') {
            opti++;
            if ("--disable".equals(opt)) {
                dump_disable_package = true;
            } else if ("--enable".equals(opt)) {
                dump_enable_package = true;
            } else if ("--enable-web".equals(opt)) {
                enable_web = true;
            } else if ("--disable-web".equals(opt)) {
                disable_web = true;
            }
        }
        if (enable_web && args.length == 2) {
            mWebViewSets.add(args[1]);
        }
        if (disable_web && args.length == 2) {
            mWebViewSets.remove(args[1]);
        }
        if (dump_disable_package) {
            if (args.length == 2) {
                disable(args[1]);
            } else if (this.mDisablePackages.size() > 0) {
                Iterator<String> it = this.mDisablePackages.iterator();
                while (it.hasNext()) {
                    String tmp = it.next();
                    pw.println(tmp);
                }
            }
        }
        if (dump_enable_package) {
            if (args.length == 2) {
                enable(args[1]);
                return;
            }
            Set<String> setKey = this.mNightModeStates.keySet();
            for (String key : setKey) {
                VivoNightModeState tmp2 = this.mNightModeStates.get(key);
                pw.println(tmp2.getPkgName() + "------disabled:" + tmp2.isDisabled());
            }
        }
    }

    private void disable(String pkg) {
        this.mDisablePackages.add(pkg);
        if (!this.mNightModeStates.containsKey(pkg)) {
            VivoNightModeState vns = new VivoNightModeState(pkg, true, 0);
            this.mNightModeStates.put(pkg, vns);
        } else {
            VivoNightModeState vns2 = this.mNightModeStates.get(pkg);
            vns2.setStates(true, 0);
        }
    }

    private void enable(String pkg) {
        int i = 0;
        int length = this.mDisablePackages.size();
        while (i < length) {
            String item = this.mDisablePackages.get(i);
            if (item.equals(pkg)) {
                this.mDisablePackages.remove(item);
                length--;
                i--;
            }
            i++;
        }
        if (!this.mNightModeStates.containsKey(pkg)) {
            VivoNightModeState vns = new VivoNightModeState(pkg, false, 0);
            this.mNightModeStates.put(pkg, vns);
        } else {
            VivoNightModeState vns2 = this.mNightModeStates.get(pkg);
            vns2.setStates(false, 0);
        }
    }

    public boolean neverChangedMode() {
        return this.firstChangeMode;
    }

    public boolean isNightModeSwitching() {
        return this.mNightModeSwitchLocked;
    }

    private void registerBroadcastReceivers() {
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction("android.intent.action.PACKAGE_ADDED");
        pkgFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        pkgFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        pkgFilter.addDataScheme("package");
        this.mContext.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.nightmode.VivoNightModeService.2
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:19:0x0038  */
            @Override // android.content.BroadcastReceiver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onReceive(android.content.Context r8, android.content.Intent r9) {
                /*
                    r7 = this;
                    if (r9 == 0) goto L6e
                    java.lang.String r0 = r9.getAction()
                    android.net.Uri r1 = r9.getData()
                    if (r1 == 0) goto L11
                    java.lang.String r2 = r1.getSchemeSpecificPart()
                    goto L12
                L11:
                    r2 = 0
                L12:
                    int r3 = r0.hashCode()
                    java.lang.String r4 = "android.intent.action.PACKAGE_ADDED"
                    switch(r3) {
                        case -810471698: goto L2e;
                        case 525384130: goto L24;
                        case 1544582882: goto L1c;
                        default: goto L1b;
                    }
                L1b:
                    goto L38
                L1c:
                    boolean r3 = r0.equals(r4)
                    if (r3 == 0) goto L1b
                    r3 = 0
                    goto L39
                L24:
                    java.lang.String r3 = "android.intent.action.PACKAGE_REMOVED"
                    boolean r3 = r0.equals(r3)
                    if (r3 == 0) goto L1b
                    r3 = 2
                    goto L39
                L2e:
                    java.lang.String r3 = "android.intent.action.PACKAGE_REPLACED"
                    boolean r3 = r0.equals(r3)
                    if (r3 == 0) goto L1b
                    r3 = 1
                    goto L39
                L38:
                    r3 = -1
                L39:
                    switch(r3) {
                        case 0: goto L5e;
                        case 1: goto L5e;
                        case 2: goto L3d;
                        default: goto L3c;
                    }
                L3c:
                    goto L6e
                L3d:
                    com.vivo.services.nightmode.VivoNightModeService r3 = com.vivo.services.nightmode.VivoNightModeService.this
                    com.vivo.services.nightmode.VivoNightModeService.m4937$$Nest$mremoveInstalledPkg(r3, r2)
                    java.lang.String r3 = "android.intent.extra.user_handle"
                    r4 = -10000(0xffffffffffffd8f0, float:NaN)
                    int r3 = r9.getIntExtra(r3, r4)
                    android.os.Bundle r5 = r9.getExtras()
                    java.lang.String r6 = "android.intent.extra.DATA_REMOVED"
                    boolean r5 = r5.getBoolean(r6)
                    if (r3 == r4) goto L6e
                    if (r5 == 0) goto L6e
                    com.vivo.services.nightmode.VivoNightModeService r4 = com.vivo.services.nightmode.VivoNightModeService.this
                    com.vivo.services.nightmode.VivoNightModeService.m4938$$Nest$mresetDarkModeStatusForMultiLand(r4, r2, r3)
                    goto L6e
                L5e:
                    com.vivo.services.nightmode.VivoNightModeService r3 = com.vivo.services.nightmode.VivoNightModeService.this
                    com.vivo.services.nightmode.VivoNightModeService.m4940$$Nest$mupdateNightModeFilter(r3, r2)
                    boolean r3 = r4.equals(r0)
                    if (r3 == 0) goto L6e
                    com.vivo.services.nightmode.VivoNightModeService r3 = com.vivo.services.nightmode.VivoNightModeService.this
                    com.vivo.services.nightmode.VivoNightModeService.m4933$$Nest$maddInstalledPkg(r3, r2)
                L6e:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.nightmode.VivoNightModeService.AnonymousClass2.onReceive(android.content.Context, android.content.Intent):void");
            }
        }, pkgFilter, 2);
    }

    public boolean isNightModeWhiteApp(String pkg) {
        boolean result = false;
        if (TextUtils.isEmpty(pkg)) {
            return false;
        }
        synchronized (this.mNightModeStates) {
            if (isInInstalledPkgList(pkg)) {
                result = !getNightModeState(pkg).isDisabled();
            }
        }
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", pkg + " isWhiteApp = " + result);
        }
        return result;
    }

    public boolean isDisableNightMode(String pkg) throws PackageManager.NameNotFoundException {
        boolean z;
        boolean whiteApp = isNightModeWhiteApp(pkg);
        try {
        } catch (Exception e) {
            VLog.d("VivoNightModeService", "isDisablePkg? " + pkg + "  get info exception", e);
        }
        if (!isInInstalledPkgList(pkg)) {
            return true;
        }
        boolean isSystemPkg = false;
        if (!this.mIsSystemPkgMap.containsKey(pkg)) {
            ApplicationInfo info = this.mPm.getApplicationInfo(pkg, 0);
            if (info != null) {
                isSystemPkg = info.isSystemApp() || info.isUpdatedSystemApp();
                this.mIsSystemPkgMap.put(pkg, Boolean.valueOf(isSystemPkg));
            } else {
                VLog.d("VivoNightModeService", "isDisablePkg? " + pkg + "  get info null");
            }
        } else {
            isSystemPkg = this.mIsSystemPkgMap.get(pkg).booleanValue();
        }
        whiteApp |= isSystemPkg;
        synchronized (this.mDisablePackages) {
            z = this.mDisablePackages.contains(pkg) || !whiteApp;
        }
        return z;
    }

    public void disableNightMode(String pkg) {
        synchronized (this.mDisablePackages) {
            if (isInInstalledPkgList(pkg) && !this.mDisablePackages.contains(pkg)) {
                this.mDisablePackages.add(pkg);
            }
        }
    }

    public boolean needForWebView(String pkg) {
        return mWebViewSets.contains(pkg);
    }

    private VivoNightModeState getNightModeState(String pkg) {
        synchronized (this.mNightModeStates) {
            if (!this.mNightModeStates.containsKey(pkg)) {
                VivoNightModeState vns = new VivoNightModeState(pkg);
                this.mNightModeStates.put(pkg, vns);
                return vns;
            }
            return this.mNightModeStates.get(pkg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readStateForUser() throws Resources.NotFoundException, NumberFormatException {
        String str;
        boolean disabled;
        int flag;
        boolean forceAppEnabled;
        boolean dontInShowList;
        boolean supportWebView;
        String str2 = "VivoNightModeService";
        try {
            if (this.mNightModeWhiteLists == null || this.mNightModeWhiteLists.isEmpty()) {
                VSlog.d("VivoNightModeService", "read state for user");
                XmlResourceParser xmlParser = this.mContext.getResources().getXml(isOverSeas() ? 51576838 : 51576837);
                while (true) {
                    int xmlEventType = xmlParser.next();
                    if (xmlEventType != 1) {
                        if (xmlEventType == 2 && "package".equals(xmlParser.getName())) {
                            String name = xmlParser.getAttributeValue(null, "name");
                            String disabledString = xmlParser.getAttributeValue(null, "disabled");
                            if (disabledString != null && !TextUtils.isEmpty(disabledString)) {
                                boolean disabled2 = Boolean.parseBoolean(disabledString);
                                disabled = disabled2;
                            } else {
                                disabled = false;
                            }
                            String flagString = xmlParser.getAttributeValue(null, VivoJumpPromptController.DEEPLINK_PARAM_FLAG);
                            if (flagString != null && !TextUtils.isEmpty(flagString)) {
                                int flag2 = Integer.parseInt(flagString);
                                flag = flag2;
                            } else {
                                flag = 0;
                            }
                            String minDisabledVersionName = xmlParser.getAttributeValue(null, "minDisabledVersionName");
                            String maxDisabledVersionName = xmlParser.getAttributeValue(null, "maxDisabledVersionName");
                            String minDisabledVersionCode = xmlParser.getAttributeValue(null, "minDisabledVersionCode");
                            String maxDisabledVersionCode = xmlParser.getAttributeValue(null, "maxDisabledVersionCode");
                            String whiteActivity = xmlParser.getAttributeValue(null, "whiteActivity");
                            String forceAppEnabledString = xmlParser.getAttributeValue(null, "forceAppEnabled");
                            if (forceAppEnabledString != null && !TextUtils.isEmpty(forceAppEnabledString)) {
                                boolean forceAppEnabled2 = Boolean.parseBoolean(forceAppEnabledString);
                                forceAppEnabled = forceAppEnabled2;
                            } else {
                                forceAppEnabled = false;
                            }
                            String dontInShowListString = xmlParser.getAttributeValue(null, "dontInShowList");
                            if (dontInShowListString != null && !TextUtils.isEmpty(dontInShowListString)) {
                                dontInShowList = Boolean.parseBoolean(dontInShowListString);
                            } else {
                                dontInShowList = false;
                            }
                            String supportWebViewString = xmlParser.getAttributeValue(null, "supportWebView");
                            if (supportWebViewString != null && !TextUtils.isEmpty(supportWebViewString)) {
                                supportWebView = Boolean.parseBoolean(supportWebViewString);
                            } else {
                                supportWebView = false;
                            }
                            boolean supportWebView2 = supportWebView;
                            boolean dontInShowList2 = dontInShowList;
                            boolean dontInShowList3 = disabled;
                            boolean forceAppEnabled3 = forceAppEnabled;
                            XmlResourceParser xmlParser2 = xmlParser;
                            String str3 = str2;
                            int flag3 = flag;
                            boolean disabled3 = disabled;
                            try {
                                processXmlAttribute(name, dontInShowList3, flag, minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode, whiteActivity, forceAppEnabled3, dontInShowList2, supportWebView2);
                                if (this.DEBUG) {
                                    str = str3;
                                    try {
                                        VSlog.d(str, "read state for user, name = " + name + ", disabled = " + disabled3 + ", flag = " + flag3 + ", minDisabledVersionName = " + minDisabledVersionName + ", maxDisabledVersionName = " + maxDisabledVersionName + ", minDisabledVersionCode = " + minDisabledVersionCode + ", maxDisabledVersionCode = " + maxDisabledVersionCode + ", whiteActivity = " + whiteActivity + ", forceAppEnabled = " + forceAppEnabled3 + ", dontInShowList = " + dontInShowList2 + ", supportWebView = " + supportWebView2);
                                    } catch (Exception e) {
                                        e = e;
                                        VSlog.e(str, "parser failed", e);
                                        return;
                                    }
                                } else {
                                    str = str3;
                                }
                                str2 = str;
                                xmlParser = xmlParser2;
                            } catch (Exception e2) {
                                e = e2;
                                str = str3;
                            }
                        }
                    } else {
                        return;
                    }
                }
            }
        } catch (Exception e3) {
            e = e3;
            str = str2;
        }
    }

    private final class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
        }
    }

    public void enableNightMode(String pkg, boolean enable, boolean byUser) {
    }

    public boolean isResumedActivity(String pkgName, String activityName) {
        if (pkgName != null && activityName != null) {
            try {
                if (isNightModeWhiteApp(pkgName) && pkgName.equals(this.mResumedPkgName)) {
                    return activityName.equals(this.mResumedActivityName);
                }
                return false;
            } catch (Exception e) {
                VLog.i("VivoNightModeService", "isResumedActivity exception, " + e);
                return false;
            }
        }
        return false;
    }

    public int getCurrentSystemUser() {
        try {
            return ActivityManager.getCurrentUser();
        } catch (Exception e) {
            VLog.e("VivoNightModeService", "VivoNightModeService::getCurrentSystemUser() failed, " + e);
            return 0;
        }
    }

    private class NightModeFilter {
        public String minDisabledVersionName = null;
        public String maxDisabledVersionName = null;
        public String minDisabledVersionCode = null;
        public String maxDisabledVersionCode = null;

        public NightModeFilter(String minDisabledVersionName, String maxDisabledVersionName, String minDisabledVersionCode, String maxDisabledVersionCode) {
            set(minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode);
        }

        public void set(String minDisabledVersionName, String maxDisabledVersionName, String minDisabledVersionCode, String maxDisabledVersionCode) {
            this.minDisabledVersionName = minDisabledVersionName;
            this.maxDisabledVersionName = maxDisabledVersionName;
            this.minDisabledVersionCode = minDisabledVersionCode;
            this.maxDisabledVersionCode = maxDisabledVersionCode;
        }
    }

    private void resetNightModeFilter() {
        synchronized (this.mNightModeFilter) {
            this.mNightModeFilter.clear();
        }
        synchronized (this.mNightModeWhiteActivity) {
            this.mNightModeWhiteActivity.clear();
        }
        synchronized (this.mNightModeForceAppEnabled) {
            this.mNightModeForceAppEnabled.clear();
        }
    }

    public boolean isInlineWhiteActivityList(ComponentName activity) {
        boolean isInList;
        synchronized (this.mNightModeWhiteActivity) {
            isInList = this.mNightModeWhiteActivity.contains(activity);
        }
        return isInList;
    }

    public boolean isForceAppEnabled(String pkg) {
        boolean isForceEnabled;
        synchronized (this.mNightModeForceAppEnabled) {
            isForceEnabled = this.mNightModeForceAppEnabled.contains(pkg);
        }
        return isForceEnabled;
    }

    private void setNightModeFilter(String pkg, String minDisabledVersionName, String maxDisabledVersionName, String minDisabledVersionCode, String maxDisabledVersionCode, String whiteActivity, boolean forceAppEnabled, boolean supportWebView) {
        if ((minDisabledVersionName != null && !TextUtils.isEmpty(minDisabledVersionName)) || ((maxDisabledVersionName != null && !TextUtils.isEmpty(maxDisabledVersionName)) || ((minDisabledVersionCode != null && !TextUtils.isEmpty(minDisabledVersionCode)) || (maxDisabledVersionCode != null && !TextUtils.isEmpty(maxDisabledVersionCode))))) {
            synchronized (this.mNightModeFilter) {
                if (!this.mNightModeFilter.containsKey(pkg)) {
                    NightModeFilter filter = new NightModeFilter(minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode);
                    this.mNightModeFilter.put(pkg, filter);
                } else {
                    NightModeFilter filter2 = this.mNightModeFilter.get(pkg);
                    filter2.set(minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode);
                }
            }
        }
        if (whiteActivity != null && !TextUtils.isEmpty(whiteActivity)) {
            synchronized (this.mNightModeWhiteActivity) {
                this.mNightModeWhiteActivity.add(new ComponentName(pkg, whiteActivity));
            }
        }
        if (forceAppEnabled) {
            synchronized (this.mNightModeForceAppEnabled) {
                this.mNightModeForceAppEnabled.add(pkg);
            }
        }
        if (supportWebView) {
            synchronized (mWebViewSets) {
                mWebViewSets.add(pkg);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNightModeFilter(String pkg) {
        if (pkg != null && !TextUtils.isEmpty(pkg) && this.mNightModeFilter.containsKey(pkg)) {
            if (inNightModeFilter(pkg)) {
                disable(pkg);
            } else {
                enable(pkg);
            }
        }
    }

    private boolean inNightModeFilter(String pkg) {
        PackageInfo info;
        try {
            if (this.mPm == null || !this.mNightModeFilter.containsKey(pkg) || (info = this.mPm.getPackageInfo(pkg, 0)) == null) {
                return false;
            }
            NightModeFilter filter = this.mNightModeFilter.get(pkg);
            String minDisabledVersionName = filter.minDisabledVersionName;
            String maxDisabledVersionName = filter.maxDisabledVersionName;
            String minDisabledVersionCode = filter.minDisabledVersionCode;
            String maxDisabledVersionCode = filter.maxDisabledVersionCode;
            String curVersionName = info.versionName;
            int curVersionCode = info.versionCode;
            boolean isMinDisabledVersionNameExists = false;
            boolean isVersionNameDisabled = false;
            boolean isMinDisabledVersionCodeExists = false;
            boolean isVersionCodeDisabled = false;
            if (minDisabledVersionName != null && !TextUtils.isEmpty(minDisabledVersionName)) {
                isMinDisabledVersionNameExists = true;
                isVersionNameDisabled = compareVersion(curVersionName, minDisabledVersionName) >= 0;
            }
            if (maxDisabledVersionName != null && !TextUtils.isEmpty(maxDisabledVersionName)) {
                int compare = compareVersion(curVersionName, maxDisabledVersionName);
                if (compare <= 0 && ((isMinDisabledVersionNameExists && isVersionNameDisabled) || !isMinDisabledVersionNameExists)) {
                    isVersionNameDisabled = true;
                } else {
                    isVersionNameDisabled = false;
                }
            }
            if (minDisabledVersionCode != null && !TextUtils.isEmpty(minDisabledVersionCode)) {
                isMinDisabledVersionCodeExists = true;
                isVersionCodeDisabled = curVersionCode >= Integer.parseInt(minDisabledVersionCode);
            }
            if (maxDisabledVersionCode != null && !TextUtils.isEmpty(maxDisabledVersionCode)) {
                if (curVersionCode <= Integer.parseInt(maxDisabledVersionCode) && ((isMinDisabledVersionCodeExists && isVersionCodeDisabled) || !isMinDisabledVersionCodeExists)) {
                    isVersionCodeDisabled = true;
                } else {
                    isVersionCodeDisabled = false;
                }
            }
            if (isVersionNameDisabled || isVersionCodeDisabled) {
                return true;
            }
            return false;
        } catch (Exception e) {
            VSlog.e("VivoNightModeService", "inNightModeFilter error " + e);
            return false;
        }
    }

    /* JADX WARN: Incorrect condition in loop: B:27:0x0056 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int compareVersion(java.lang.String r11, java.lang.String r12) {
        /*
            r10 = this;
            r0 = -1
            if (r11 == 0) goto L69
            if (r12 == 0) goto L69
            boolean r1 = android.text.TextUtils.isEmpty(r11)
            if (r1 != 0) goto L69
            boolean r1 = android.text.TextUtils.isEmpty(r12)
            if (r1 != 0) goto L69
            boolean r1 = r11.equals(r12)
            r2 = 0
            if (r1 == 0) goto L19
            return r2
        L19:
            java.lang.String r1 = "\\."
            java.lang.String[] r3 = r11.split(r1)
            java.lang.String[] r1 = r12.split(r1)
            int r4 = r3.length
            int r5 = r1.length
            int r4 = java.lang.Math.min(r4, r5)
            r5 = 0
            r6 = 0
        L2b:
            if (r5 >= r4) goto L40
            if (r6 != 0) goto L40
            r7 = r3[r5]
            int r7 = java.lang.Integer.parseInt(r7)
            r8 = r1[r5]
            int r8 = java.lang.Integer.parseInt(r8)
            int r6 = r7 - r8
            int r5 = r5 + 1
            goto L2b
        L40:
            r7 = 1
            if (r6 != 0) goto L65
            r8 = 0
            r8 = r5
        L45:
            int r9 = r3.length
            if (r8 >= r9) goto L54
            r9 = r3[r8]
            int r9 = java.lang.Integer.parseInt(r9)
            if (r9 <= 0) goto L51
            return r7
        L51:
            int r8 = r8 + 1
            goto L45
        L54:
            r7 = r5
        L55:
            int r8 = r1.length
            if (r7 >= r8) goto L64
            r8 = r1[r7]
            int r8 = java.lang.Integer.parseInt(r8)
            if (r8 <= 0) goto L61
            return r0
        L61:
            int r7 = r7 + 1
            goto L55
        L64:
            return r2
        L65:
            if (r6 <= 0) goto L68
            r0 = r7
        L68:
            return r0
        L69:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.nightmode.VivoNightModeService.compareVersion(java.lang.String, java.lang.String):int");
    }

    private boolean isOverSeas() {
        if (this.FEATURE_OVER_SEAS == null || TextUtils.isEmpty(this.FEATURE_OVER_SEAS)) {
            this.FEATURE_OVER_SEAS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL);
        }
        return "yes".equals(this.FEATURE_OVER_SEAS);
    }

    private void processXmlAttribute(String name, boolean disabled, int flag, String minDisabledVersionName, String maxDisabledVersionName, String minDisabledVersionCode, String maxDisabledVersionCode, String whiteActivity, boolean forceAppEnabled, boolean dontInShowList, boolean supportWebView) {
        boolean disabled2;
        if (!TextUtils.isEmpty(name)) {
            setNightModeFilter(name, minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode, whiteActivity, forceAppEnabled, supportWebView);
            if (!inNightModeFilter(name)) {
                disabled2 = disabled;
            } else {
                disabled2 = true;
            }
            VivoNightModeState vns = new VivoNightModeState(name, disabled2, flag);
            synchronized (this.mNightModeStates) {
                if (getNightModeState(name).getFlag() != 1 || flag == 2) {
                    getNightModeState(name).copyFrom(vns);
                }
            }
            synchronized (this.mDisablePackages) {
                this.mDisablePackages.remove(name);
            }
            if (dontInShowList) {
                addNotInShowList(name);
            }
        }
    }

    private void initUnifiedConfigs() {
        try {
            this.mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            if (this.mVivoFrameworkFactory != null) {
                VSlog.d("VivoNightModeService", "init unified config");
                this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
                initUnifiedLists();
                parseNightModeWhiteLists();
                parseNightModeWebViewWhiteLists();
            }
        } catch (Exception e) {
            VSlog.e("VivoNightModeService", "init unified configs error, " + e);
        }
    }

    private void initUnifiedLists() {
        if (this.mConfigurationManager != null) {
            VSlog.d("VivoNightModeService", "init unified list");
            this.mNightModeWhiteLists = this.mConfigurationManager.getContentValuesList(NIGHT_MODE_LIST_PATH, STR_NIGHT_MODE_WHITELIST);
            this.mConfigurationManager.registerObserver(this.mNightModeWhiteLists, this.mNightModeWhiteListsObserver);
            this.mNightModeWebViewWhiteLists = this.mConfigurationManager.getContentValuesList(NIGHT_MODE_LIST_PATH, STR_NIGHT_MODE_WEBVIEW_WHITELIST);
            this.mConfigurationManager.registerObserver(this.mNightModeWebViewWhiteLists, this.mNightModeWebViewWhiteListsObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseNightModeWhiteLists() throws NumberFormatException {
        Iterator<Map.Entry<String, ContentValues>> it;
        ContentValues cv;
        String name;
        boolean disabled;
        boolean dontInShowList;
        boolean disabled2 = false;
        int flag = 0;
        boolean forceAppEnabled = false;
        try {
            if (this.mNightModeWhiteLists != null) {
                VSlog.d("VivoNightModeService", "parse night mode white list");
                HashMap<String, ContentValues> mNightModeWhiteListMap = this.mNightModeWhiteLists.getValues();
                synchronized (this.mNightModeStates) {
                    this.mNightModeStates.clear();
                }
                resetNightModeFilter();
                resetNotInShowList();
                Iterator<Map.Entry<String, ContentValues>> it2 = mNightModeWhiteListMap.entrySet().iterator();
                while (it2.hasNext()) {
                    Map.Entry<String, ContentValues> entry = it2.next();
                    String name2 = entry.getKey();
                    ContentValues cv2 = entry.getValue();
                    if (cv2 == null) {
                        it = it2;
                        cv = cv2;
                        name = name2;
                    } else {
                        it = it2;
                        String tmpString = cv2.getAsString("disabled");
                        if (tmpString != null && !TextUtils.isEmpty(tmpString)) {
                            disabled = Boolean.parseBoolean(tmpString);
                        } else {
                            disabled = disabled2;
                        }
                        String tmpString2 = cv2.getAsString(VivoJumpPromptController.DEEPLINK_PARAM_FLAG);
                        if (tmpString2 != null && !TextUtils.isEmpty(tmpString2)) {
                            flag = Integer.parseInt(tmpString2);
                        }
                        String minDisabledVersionName = cv2.getAsString("minDisabledVersionName");
                        String maxDisabledVersionName = cv2.getAsString("maxDisabledVersionName");
                        String minDisabledVersionCode = cv2.getAsString("minDisabledVersionCode");
                        String maxDisabledVersionCode = cv2.getAsString("maxDisabledVersionCode");
                        String whiteActivity = cv2.getAsString("whiteActivity");
                        String tmpString3 = cv2.getAsString("forceAppEnabled");
                        if (tmpString3 != null && !TextUtils.isEmpty(tmpString3)) {
                            forceAppEnabled = Boolean.parseBoolean(tmpString3);
                        }
                        String tmpString4 = cv2.getAsString("dontInShowList");
                        if (tmpString4 != null && !TextUtils.isEmpty(tmpString4)) {
                            dontInShowList = Boolean.parseBoolean(tmpString4);
                        } else {
                            dontInShowList = false;
                        }
                        int flag2 = flag;
                        boolean forceAppEnabled2 = forceAppEnabled;
                        boolean dontInShowList2 = dontInShowList;
                        cv = cv2;
                        boolean disabled3 = disabled;
                        processXmlAttribute(name2, disabled, flag2, minDisabledVersionName, maxDisabledVersionName, minDisabledVersionCode, maxDisabledVersionCode, whiteActivity, forceAppEnabled2, dontInShowList2, false);
                        if (!this.DEBUG) {
                            name = name2;
                            flag = flag2;
                            forceAppEnabled = forceAppEnabled2;
                        } else {
                            name = name2;
                            flag = flag2;
                            forceAppEnabled = forceAppEnabled2;
                            VSlog.d("VivoNightModeService", "parse night mode lists, name = " + name + ", disabled = " + disabled3 + ", flag = " + flag + ", minDisabledVersionName = " + minDisabledVersionName + ", maxDisabledVersionName = " + maxDisabledVersionName + ", minDisabledVersionCode = " + minDisabledVersionCode + ", maxDisabledVersionCode = " + maxDisabledVersionCode + ", whiteActivity = " + whiteActivity + ", forceAppEnabled = " + forceAppEnabled + ", dontInShowList = " + dontInShowList2);
                        }
                        disabled2 = disabled3;
                    }
                    it2 = it;
                }
            }
        } catch (Exception e) {
            VSlog.e("VivoNightModeService", "parse night mode lists error, " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseNightModeWebViewWhiteLists() {
        try {
            if (this.mNightModeWebViewWhiteLists != null) {
                VSlog.d("VivoNightModeService", "parse night mode webview list");
                HashMap<String, ContentValues> mNightModeWebviewWhiteListMap = this.mNightModeWebViewWhiteLists.getValues();
                if (!mNightModeWebviewWhiteListMap.isEmpty()) {
                    mWebViewSets.clear();
                }
                for (Map.Entry<String, ContentValues> entry : mNightModeWebviewWhiteListMap.entrySet()) {
                    String name = entry.getKey();
                    mWebViewSets.add(name);
                    if (this.DEBUG) {
                        VSlog.d("VivoNightModeService", "parse night mode webview lists, name = " + name);
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e("VivoNightModeService", "parse night mode webview lists error, " + e);
        }
    }

    /* renamed from: com.vivo.services.nightmode.VivoNightModeService$3, reason: invalid class name */
    class AnonymousClass3 extends ConfigurationObserver {
        AnonymousClass3() {
        }

        public void onConfigChange(String file, final String name) {
            VivoNightModeService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.nightmode.VivoNightModeService$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws Resources.NotFoundException, NumberFormatException {
                    this.f$0.lambda$onConfigChange$0(name);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0(String name) throws Resources.NotFoundException, NumberFormatException {
            VSlog.d("VivoNightModeService", "white list changes, name = " + name);
            VivoNightModeService.this.mNightModeWhiteLists = VivoNightModeService.this.mConfigurationManager.getContentValuesList(VivoNightModeService.NIGHT_MODE_LIST_PATH, VivoNightModeService.STR_NIGHT_MODE_WHITELIST);
            VivoNightModeService.this.parseNightModeWhiteLists();
            VivoNightModeService.this.readStateForUser();
            VivoNightModeService.this.resetNightModeThridAppMap();
            VivoNightModeService.this.getNightModeThirdAppMap();
        }
    }

    /* renamed from: com.vivo.services.nightmode.VivoNightModeService$4, reason: invalid class name */
    class AnonymousClass4 extends ConfigurationObserver {
        AnonymousClass4() {
        }

        public void onConfigChange(String file, final String name) {
            VivoNightModeService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.nightmode.VivoNightModeService$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0(name);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0(String name) {
            VSlog.d("VivoNightModeService", "webview list changes, name = " + name);
            VivoNightModeService.this.mNightModeWebViewWhiteLists = VivoNightModeService.this.mConfigurationManager.getContentValuesList(VivoNightModeService.NIGHT_MODE_LIST_PATH, VivoNightModeService.STR_NIGHT_MODE_WEBVIEW_WHITELIST);
            VivoNightModeService.this.parseNightModeWebViewWhiteLists();
        }
    }

    private boolean shouldLimitGreyValue() {
        if (PANEL_GREY_LIMIT == 0 || this.mContext == null) {
            isRectifyGreyValueFinished = true;
            return false;
        }
        try {
            ContentResolver contentResolver = this.mContext.getContentResolver();
            if (contentResolver != null) {
                int userId = contentResolver.getUserId();
                if (userId == 999) {
                    userId = 0;
                }
                int nightModeLevel = Settings.System.getIntForUser(contentResolver, "vivo_nightmode_level", 0, userId);
                int isGreyValueRectified = Settings.System.getIntForUser(contentResolver, SETTINGS_KEY_GREY_VALUE_RECTIFIED, 0, userId);
                boolean isGreyValueFirstRectify = isGreyValueRectified == 0;
                int maxGreyRange = (int) (NightModeUtils.INVERT_MATRIX_OFFSET_LIGHTEST - 127.5f);
                int validGreyLimit = PANEL_GREY_LIMIT > maxGreyRange ? maxGreyRange : PANEL_GREY_LIMIT;
                nightModeGreyRectifyLevel = 100 - ((validGreyLimit * 100) / maxGreyRange);
                if ((isGreyValueFirstRectify && nightModeLevel > nightModeGreyRectifyLevel) || isGreyValueRectified == 1) {
                    nightModeRectifiedOffsetLightest = Math.min(validGreyLimit + 127.5f, NightModeUtils.INVERT_MATRIX_OFFSET_LIGHTEST);
                    if (isGreyValueFirstRectify) {
                        Settings.System.putIntForUser(contentResolver, SETTINGS_KEY_GREY_VALUE_RECTIFIED, 1, userId);
                    }
                    isRectifyGreyValueFinished = true;
                    VSlog.d("VivoNightModeService", "rectified offset is " + nightModeRectifiedOffsetLightest + ", limit = " + validGreyLimit);
                    return true;
                }
                if (isGreyValueFirstRectify) {
                    Settings.System.putIntForUser(contentResolver, SETTINGS_KEY_GREY_VALUE_RECTIFIED, 2, userId);
                }
                isRectifyGreyValueFinished = true;
                VSlog.d("VivoNightModeService", "don't rectify offset");
            }
        } catch (Exception e) {
            VLog.e("VivoNightModeService", "limit grey value error " + e);
        }
        return false;
    }

    public boolean isRectifyGreyValueFinished() {
        return isRectifyGreyValueFinished;
    }

    public float getLimitedGreyValue() {
        return nightModeRectifiedOffsetLightest;
    }

    private void initThirdAppInfo() {
        try {
            initSystemUid();
            readDisabledThirdApp();
            getDisabledThirdAppSetFromString();
            resetNightModeThridAppMap();
            getNightModeThirdAppMap();
        } catch (Exception e) {
            VLog.e("VivoNightModeService", "init third app info error " + e);
        }
    }

    private void initSystemUid() {
        this.mCurSystemUid = getCurrentSystemUser();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.USER_SWITCHED");
        this.mContext.registerReceiver(new UserSwitchedReceiver(), filter);
    }

    private final class UserSwitchedReceiver extends BroadcastReceiver {
        private UserSwitchedReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            int currentId = intent.getIntExtra("android.intent.extra.user_handle", 0);
            VivoNightModeService.this.mCurSystemUid = currentId != 999 ? currentId : 0;
            VLog.d("VivoNightModeService", "user switched to " + VivoNightModeService.this.mCurSystemUid);
        }
    }

    public Map<String, Boolean> getNightModeThirdAppMap() {
        Map<String, Boolean> map;
        try {
            if (this.mNightModeStates != null && !this.mNightModeStates.isEmpty()) {
                synchronized (this.mThirdAppMap) {
                    if (this.mThirdAppMap != null && this.mThirdAppMap.isEmpty()) {
                        Set<String> keySet = this.mNightModeStates.keySet();
                        for (String key : keySet) {
                            VivoNightModeState valueState = this.mNightModeStates.get(key);
                            String pkg = valueState.getPkgName();
                            boolean isInDisabledThirdAppSet = isInDisabledThirdAppSet(pkg);
                            if ((!valueState.isDisabled() || isInDisabledThirdAppSet) && isFitThirdAppList(pkg)) {
                                if (isInDisabledThirdAppSet) {
                                    this.mThirdAppMap.put(pkg, false);
                                } else {
                                    this.mThirdAppMap.put(pkg, true);
                                }
                                if (this.DEBUG) {
                                    VSlog.d("VivoNightModeService", "get third app list, pkg = " + pkg);
                                }
                            }
                        }
                    }
                    map = this.mThirdAppMap;
                }
                return map;
            }
            return null;
        } catch (Exception e) {
            VLog.e("VivoNightModeService", "get third map error, " + e);
            return null;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:10:0x0019  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean isFitThirdAppList(java.lang.String r7) throws android.content.pm.PackageManager.NameNotFoundException {
        /*
            r6 = this;
            r0 = 1
            r1 = 1
            r2 = 0
            android.content.pm.PackageManager r3 = r6.mPm     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L1c
            android.content.pm.ApplicationInfo r3 = r3.getApplicationInfo(r7, r2)     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L1c
            if (r3 == 0) goto L1b
            boolean r4 = r3.isSystemApp()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L1c
            if (r4 != 0) goto L19
            boolean r4 = r3.isUpdatedSystemApp()     // Catch: android.content.pm.PackageManager.NameNotFoundException -> L1c
            if (r4 != 0) goto L19
            r4 = r1
            goto L1a
        L19:
            r4 = r2
        L1a:
            r0 = r4
        L1b:
            goto L36
        L1c:
            r3 = move-exception
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "isFitThirdAppList error, "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r3)
            java.lang.String r4 = r4.toString()
            java.lang.String r5 = "VivoNightModeService"
            com.vivo.common.utils.VLog.e(r5, r4)
        L36:
            java.util.ArrayList r3 = vivo.app.nightmode.NightModeController.BLACK_PACKAGE_LIST
            boolean r3 = r3.contains(r7)
            if (r3 != 0) goto L49
            java.util.ArrayList<java.lang.String> r3 = com.vivo.services.nightmode.VivoNightModeService.DONT_IN_SHOW_PACKAGE_LIST
            boolean r3 = r3.contains(r7)
            if (r3 != 0) goto L49
            if (r0 == 0) goto L49
            goto L4a
        L49:
            r1 = r2
        L4a:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.nightmode.VivoNightModeService.isFitThirdAppList(java.lang.String):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetNightModeThridAppMap() {
        synchronized (this.mThirdAppMap) {
            this.mThirdAppMap.clear();
        }
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "reset night mode app map");
        }
    }

    private void resetNotInShowList() {
        synchronized (DONT_IN_SHOW_PACKAGE_LIST) {
            DONT_IN_SHOW_PACKAGE_LIST.clear();
        }
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "reset not in show list");
        }
    }

    private void addNotInShowList(String pkg) {
        synchronized (DONT_IN_SHOW_PACKAGE_LIST) {
            DONT_IN_SHOW_PACKAGE_LIST.add(pkg);
        }
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "add not in show list, pkg = " + pkg);
        }
    }

    private void readDisabledThirdApp() {
        this.mDisabledThirdAppString = Settings.System.getStringForUser(this.mContext.getContentResolver(), SETTINGS_DISABLED_THIRD_APP, this.mCurSystemUid);
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "read disabled app, " + this.mDisabledThirdAppString);
        }
    }

    private void saveDisabledThirdApp() {
        Settings.System.putStringForUser(this.mContext.getContentResolver(), SETTINGS_DISABLED_THIRD_APP, this.mDisabledThirdAppString, this.mCurSystemUid);
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "save disabled app, " + this.mDisabledThirdAppString + ", mCurSystemUid = " + this.mCurSystemUid);
        }
    }

    private void getDisabledThirdAppSetFromString() {
        this.mDisabledThirdAppSet.clear();
        if (this.mDisabledThirdAppString != null) {
            String[] pkgSet = this.mDisabledThirdAppString.split(";");
            for (String pkg : pkgSet) {
                if (pkg != null && !TextUtils.isEmpty(pkg) && !this.mDisabledThirdAppSet.contains(pkg)) {
                    this.mDisabledThirdAppSet.add(pkg);
                    disable(pkg);
                }
            }
        }
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "get disabled app set, " + this.mDisabledThirdAppSet.toString());
        }
    }

    private void setDisabledThirdAppSetToString() {
        StringBuilder strBuilder = new StringBuilder();
        if (this.mDisabledThirdAppSet != null) {
            Iterator<String> it = this.mDisabledThirdAppSet.iterator();
            while (it.hasNext()) {
                String pkg = it.next();
                strBuilder.append(pkg).append(";");
            }
        }
        this.mDisabledThirdAppString = strBuilder.toString();
        if (this.DEBUG) {
            VSlog.d("VivoNightModeService", "set disabled app str, " + this.mDisabledThirdAppString);
        }
    }

    private void updateThirdAppMap(String pkg, boolean state) {
        synchronized (this.mThirdAppMap) {
            if (this.mThirdAppMap != null) {
                this.mThirdAppMap.put(pkg, Boolean.valueOf(state));
                VSlog.d("VivoNightModeService", "updateThirdAppMap, pkg = " + pkg + ", state = " + state);
            }
        }
    }

    private boolean isInDisabledThirdAppSet(String pkgName) {
        return this.mDisabledThirdAppSet != null && this.mDisabledThirdAppSet.contains(pkgName);
    }

    public boolean enableThirdAppNightMode(String pkgName) {
        if (pkgName != null && !TextUtils.isEmpty(pkgName) && this.mNightModeStates.containsKey(pkgName) && this.mDisabledThirdAppSet != null && this.mDisabledThirdAppSet.contains(pkgName)) {
            this.mDisabledThirdAppSet.remove(pkgName);
            setDisabledThirdAppSetToString();
            saveDisabledThirdApp();
            updateThirdAppMap(pkgName, true);
            enable(pkgName);
            notifyNightModeAppStateChanged(pkgName, true);
            VSlog.d("VivoNightModeService", "enable app night mode " + pkgName);
            return true;
        }
        return false;
    }

    public boolean disableThirdAppNightMode(String pkgName) {
        if (pkgName == null || TextUtils.isEmpty(pkgName) || !this.mNightModeStates.containsKey(pkgName) || this.mDisabledThirdAppSet == null || this.mDisabledThirdAppSet.contains(pkgName)) {
            return false;
        }
        this.mDisabledThirdAppSet.add(pkgName);
        setDisabledThirdAppSetToString();
        saveDisabledThirdApp();
        updateThirdAppMap(pkgName, false);
        disable(pkgName);
        notifyNightModeAppStateChanged(pkgName, false);
        VSlog.d("VivoNightModeService", "disable app night mode " + pkgName);
        return true;
    }

    private boolean isCallbackRegistered(INightModeAppConfigChangeCallback callback) {
        synchronized (this) {
            int i = this.mConfigChangeListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    INightModeAppConfigChangeCallback listener = this.mConfigChangeListener.getBroadcastItem(i2);
                    if (listener != null && callback.asBinder() == listener.asBinder()) {
                        this.mConfigChangeListener.finishBroadcast();
                        return true;
                    }
                    i = i2;
                } else {
                    this.mConfigChangeListener.finishBroadcast();
                    return false;
                }
            }
        }
    }

    public boolean registerNightModeAppConfigChangedListener(INightModeAppConfigChangeCallback callback) {
        boolean zRegister;
        if (callback == null || isCallbackRegistered(callback)) {
            return false;
        }
        synchronized (this) {
            zRegister = this.mConfigChangeListener.register(callback);
        }
        return zRegister;
    }

    public boolean unregisterNightModeAppConfigChangedListener(INightModeAppConfigChangeCallback callback) {
        boolean zUnregister;
        if (callback == null) {
            return false;
        }
        synchronized (this) {
            zUnregister = this.mConfigChangeListener.unregister(callback);
        }
        return zUnregister;
    }

    private void notifyNightModeAppStateChanged(String appName, boolean isNightModeOn) {
        synchronized (this) {
            int i = this.mConfigChangeListener.beginBroadcast();
            while (true) {
                int i2 = i - 1;
                if (i > 0) {
                    INightModeAppConfigChangeCallback callback = this.mConfigChangeListener.getBroadcastItem(i2);
                    if (callback != null) {
                        try {
                            callback.onNightModeAppStateChanged(appName, isNightModeOn);
                        } catch (Exception e) {
                            VSlog.e("VivoNightModeService", "notify webview evaluate changed error " + e);
                        }
                    }
                    i = i2;
                } else {
                    this.mConfigChangeListener.finishBroadcast();
                }
            }
        }
    }

    private void initInstalledPkgInfo() {
        PackageManager pkgManager;
        try {
            if (this.mContext != null && (pkgManager = this.mContext.getPackageManager()) != null) {
                List<PackageInfo> pkgInfoList = pkgManager.getInstalledPackages(0);
                synchronized (this.mInstalledPkgList) {
                    for (PackageInfo info : pkgInfoList) {
                        this.mInstalledPkgList.add(info.packageName);
                    }
                }
                if (this.DEBUG) {
                    VSlog.i("VivoNightModeService", "initInstalledPkgInfo, list = " + this.mInstalledPkgList.toString());
                }
            }
        } catch (Exception e) {
            VSlog.w("VivoNightModeService", "init installed pkg error " + e);
        }
    }

    private boolean isInInstalledPkgList(String pkg) {
        boolean isInstalledPkg;
        synchronized (this.mInstalledPkgList) {
            isInstalledPkg = this.mInstalledPkgList.contains(pkg);
        }
        return isInstalledPkg || isPrivacySpaceApplication(pkg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addInstalledPkg(String pkg) {
        synchronized (this.mInstalledPkgList) {
            if (!this.mInstalledPkgList.contains(pkg)) {
                this.mInstalledPkgList.add(pkg);
                VSlog.i("VivoNightModeService", "add installed pkg " + pkg);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeInstalledPkg(String pkg) {
        synchronized (this.mInstalledPkgList) {
            if (this.mInstalledPkgList.contains(pkg)) {
                this.mInstalledPkgList.remove(pkg);
                VSlog.i("VivoNightModeService", "remove installed pkg " + pkg);
            }
        }
    }

    private boolean isPrivacySpaceApplication(String packageName) {
        boolean isXspaceApp = false;
        if (this.mPm != null && !TextUtils.isEmpty(packageName)) {
            long identity = Binder.clearCallingIdentity();
            try {
                try {
                    isXspaceApp = this.mPm.getVHiddenApplicaiton(packageName) == 4;
                } catch (Exception e) {
                    VSlog.e("VivoNightModeService", "isPrivacySpaceApplication Error:" + e.getMessage());
                }
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
        return isXspaceApp;
    }

    private void initNightCssConfigs() {
        try {
            this.configMgr = VivoFrameworkFactory.getFrameworkFactoryImpl().getConfigurationManager();
            if (this.configMgr != null) {
                this.mRawNightCss = this.configMgr.getRawFileContent(STR_ONLINE_NIGHT_CSS);
                this.configMgr.registerObserver(this.mRawNightCss, this.mRawNightCssStringObserver);
            }
            if (this.mRawNightCss != null) {
                this.mRawNightCssString = this.mRawNightCss.getFileContent();
            }
        } catch (Exception e) {
            VSlog.e("VivoNightModeService", "init NightCss configs fail! message = " + e.getMessage());
        }
    }

    /* renamed from: com.vivo.services.nightmode.VivoNightModeService$5, reason: invalid class name */
    class AnonymousClass5 extends ConfigurationObserver {
        AnonymousClass5() {
        }

        public void onConfigChange(String file, String name) {
            VivoNightModeService.this.mHandler.post(new Runnable() { // from class: com.vivo.services.nightmode.VivoNightModeService$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            VSlog.d("VivoNightModeService", "NightCss changed");
            if (VivoNightModeService.this.configMgr != null) {
                VivoNightModeService.this.mRawNightCss = VivoNightModeService.this.configMgr.getRawFileContent(VivoNightModeService.STR_ONLINE_NIGHT_CSS);
                if (VivoNightModeService.this.mRawNightCss != null) {
                    VivoNightModeService.this.mRawNightCssString = VivoNightModeService.this.mRawNightCss.getFileContent();
                }
            }
        }
    }

    public String getNightCssString() {
        if (this.mRawNightCssString != null && !TextUtils.isEmpty(this.mRawNightCssString)) {
            return this.mRawNightCssString;
        }
        VSlog.e("VivoNightModeService", "get RawNightCssString null!");
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetDarkModeStatusForMultiLand(String pkg, int uid) {
        if (Application.isNeedRectifyApps(pkg)) {
            saveDarkModeStatusForMultiLand(Application.getMutliLandDarkModeStatusDbName(pkg), 2, uid);
            VLog.d("VivoNightModeService", "resetDarkModeStatusForMultiLand, pkg = " + pkg + ", uid = " + uid);
        }
    }

    public void saveDarkModeStatusForMultiLand(String dbName, int state, int uid) {
        long origId = Binder.clearCallingIdentity();
        if (dbName != null) {
            try {
                try {
                    if (this.sDbNameForMultiLand.contains(dbName)) {
                        Settings.System.putIntForUser(this.mContext.getContentResolver(), dbName, state, uid);
                        VLog.d("VivoNightModeService", "saveSettingsForMultiLand, state = " + state + ", uid = " + uid + ", pkg: " + this.mContext.getPackageName());
                    }
                } catch (Exception e) {
                    VLog.w("VivoNightModeService", "saveDarkModeStatusForMultiLand error, " + e);
                }
            } finally {
                Binder.restoreCallingIdentity(origId);
            }
        }
    }
}
