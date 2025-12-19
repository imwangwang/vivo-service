package com.android.server.am;

import android.app.ActivityManagerInternal;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManagerInternal;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.AtomicFile;
import android.util.Xml;
import com.android.server.LocalServices;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.pm.pkg.AndroidPackage;
import com.bbk.appstore.frameworkassist.IFrameworkAssistAidlInterface;
import com.vivo.dmgen.Dmgen;
import com.vivo.services.nps.statistics.FwNpsStatsInfo;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vboost.VBoostConstants;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.StringList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppCrashRescueUtil {
    private static final String ALLOW_ALL_NEKEYWORD_IDENTIFICATION = "all_ne_keyword";
    private static final String APPCRASH_ALLOWED_BLOCK_PROCESS_START_PACKAGE = "allowed_block_pkg";
    private static final int APPCRASH_DELETEDEX_DONE_PROCESSING = 2;
    private static final int APPCRASH_DELETEDEX_FAIL_PROCESSING = 3;
    private static final int APPCRASH_DELETEDEX_NO_PROCESSING = 0;
    private static final int APPCRASH_DELETEDEX_UNDER_PROCESSING = 1;
    private static final int APPCRASH_DOWNLOADAPK_DONE_PROCESSING = 6;
    private static final int APPCRASH_DOWNLOADAPK_FAIL_PROCESSING = 7;
    private static final int APPCRASH_DOWNLOADAPK_NO_PROCESSING = 4;
    private static final int APPCRASH_DOWNLOADAPK_UNDER_PROCESSING = 5;
    private static final int APPCRASH_INSTALLORIAPK_DONE_PROCESSING = 14;
    private static final int APPCRASH_INSTALLORIAPK_EXCEPTION_PROCESSING = 12;
    private static final int APPCRASH_INSTALLORIAPK_FAIL_PROCESSING = 15;
    private static final int APPCRASH_INSTALLORIAPK_NO_PROCESSING = 19;
    private static final int APPCRASH_INSTALLORIAPK_UNDER_PROCESSING = 13;
    private static final String APPCRASH_ODEX_DAMAGE_ERROR_TYPE_NAME = "odex_err_type";
    private static final int APPCRASH_REINSTALL_DONE_PROCESSING = 10;
    private static final int APPCRASH_REINSTALL_EXCEPTION_PROCESSING = 8;
    private static final int APPCRASH_REINSTALL_FAIL_PROCESSING = 11;
    private static final int APPCRASH_REINSTALL_NO_PROCESSING = 18;
    private static final int APPCRASH_REINSTALL_UNDER_PROCESSING = 9;
    private static final int APPCRASH_RESCANABI_DONE_PROCESSING = 16;
    private static final int APPCRASH_RESCANABI_FAIL_PROCESSING = 17;
    private static final String APPCRASH_RESCUE_3PARTY_LIST_NAME = "allow_thirdparty_app_list";
    private static final String APPCRASH_RESCUE_CONFIG_FILE = "/data/bbkcore/AppcrashRescue_config_1.0.xml";
    private static final String APPCRASH_RESCUE_JE_TYPE_NAME = "je_type";
    private static final String APPCRASH_RESCUE_NE_KEYWORD_NAME = "ne_keyword";
    private static final String APPCRASH_RESCUE_NE_TYPE_NAME = "ne_type";
    private static final String APPCRASH_RESCUE_SWITCH_NAME = "appcrash_switch";
    private static final String APPCRASH_RESCUE_UPDATE_TIMES_MAX_NAME = "update_times_max";
    private static AtomicFile APPCRASH_SAVING_FILE = null;
    private static ExecutorService APPCRASH_THREADPOLL = null;
    private static final String APPINFO_TAG = "name_times_downloadid";
    private static final String APPRESCUERECORD_TAG = "AppRescueRecord";
    private static final String CRASH_TAG = "AppCrashRescue";
    private static final String DOWNLOADFILE_IDENTIFICATION = "_rescue_";
    private static final String FILE_EXCEPTION_PROP = "debug.vivo.file.exception";
    private static final int FLAG_RESCUE_SUCCEED = Integer.MIN_VALUE;
    private static final String IS_DEBUG_MODE_VALUE = "com.vivo.crashrescue.debug";
    private static final boolean IS_STRICT_PROJECT = false;
    private static final int MSG_CHECK_RESCUE_SUCCEED = 101;
    private static final int MSG_REQUEST_UNBIND = 100;
    private static final String NULL_CONFIGFILE_IDENTIFICATION = "dynamic_config_null";
    private static final String REQUEST_DOWNLOADURL_SUFFIX = "&params=downloadUrl";
    private static final String RESCUEAPPINFO_TAG = "RescueAppInfo";
    private static final int RESULT_RIGHT = 200;
    private static final int TIMEOUT_HTTP_SERVER_CONNECTTING = 5000;
    private static final int TIMEOUT_HTTP_SERVER_READ = 5000;
    private static final String UPDATETIMES_FILE = "appcrash.xml";
    private static final String VIVO_BBKLOG_ACTION = "android.vivo.bbklog.action.CHANGED";
    private static StringList sAllowedBlockedPkgStringList;
    private static ConfigManagerUtil sConfigManagerUtil;
    private static ConfigurationObserver sConfiguration3partyListObserver;
    private static ConfigurationObserver sConfigurationAllowedBlockedPkgListObserver;
    private static ConfigurationObserver sConfigurationJETypeListObserver;
    private static AbsConfigurationManager sConfigurationManager;
    private static ConfigurationObserver sConfigurationNEKeywordListObserver;
    private static ConfigurationObserver sConfigurationNETypeListObserver;
    private static ConfigurationObserver sConfigurationOdexErrTypeListObserver;
    private static ConfigurationObserver sConfigurationSwitchObserver;
    private static ConfigurationObserver sConfigurationUpdateTimesObserver;
    private static StringList sDexFileDamageErrorTypeStringList;
    private static AppCrashRescueUtil sInstance;
    private static StringList sRescue3partyAppStringList;
    private static StringList sRescueJETypeStringList;
    private static StringList sRescueNEKeywordStringList;
    private static StringList sRescueNETypeStringList;
    private static StringList sRescueSwitchStringList;
    private static StringList sRescueUpdateTimeStringList;
    private static IFrameworkAssistAidlInterface sVivoAppStoreProxy;
    private VivoAppStoreDeathRecipient VivoAppStoreDeathRecipient;
    private ActivityManagerInternal mAMI;
    private AppCrashBroadcastReceiver mAppCrashBroadcastReceiver;
    private Handler mAppErrorHandler;
    private final Context mContext;
    private DebugModeObserver mDebugModeObserver;
    private DownloadManager mDownloadManager;
    PackageManagerInternal mPackageManagerInt;
    private final ActivityManagerService mService;
    private static boolean LOGDEBUG = false;
    private static ConcurrentHashMap<String, CrashAppInfo> crashAppInfoMap = new ConcurrentHashMap<>();
    private static String localDownloadDirectory = null;
    private static final Object APPCRASHLOCK = new Object();
    private static String REQUEST_DOWNLOADURL_PRIFIX = null;
    private static final boolean IS_OVERSEA_TYPE = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, "").equals("yes");
    private static boolean sIsDebugMode = false;
    private static List<String> sRescueSwitchList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.1
        {
            add("open");
        }
    };
    public static boolean sRescueSwitch = true;
    private static int sUpdateTimesMax = 3;
    private static int sDatalostCompareTimes = 2;
    private static List<String> sRescue3partyAppList = new ArrayList();
    private static List<String> sRescueNETypeList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.2
        {
            add("Aborted");
            add("Segmentation fault");
            add("Illegal instruction");
        }
    };
    private static List<String> sRescueJETypeList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.3
        {
            add("android.content.res.Resources$NotFoundException");
            add("java.lang.NoSuchMethodError");
            add("java.lang.ClassNotFoundException");
            add("java.lang.NoClassDefFoundError");
            add("java.lang.UnsatisfiedLinkError");
            add("java.lang.VerifyError");
            add("java.lang.NoSuchFieldError");
            add("java.lang.ExceptionInInitializerError");
        }
    };
    private static List<String> sRescueNEKeywordList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.4
        {
            add(AppCrashRescueUtil.ALLOW_ALL_NEKEYWORD_IDENTIFICATION);
        }
    };
    private static List<String> sRescueUpdateTimesMaxList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.5
        {
            add("3");
        }
    };
    private static List<String> sDexFileDamageErrorTypeList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.6
        {
            add("ClassStatus::kLast");
            add("OatDexFile::GetOatClass");
            add("DexFile::kDexNoIndex16");
            add("java.lang.VerifyError");
            add("VdexFile::GetQuickenedInfoOf");
            add("art::HInstructionBuilder");
            add("range0_.InSource");
            add("decompressed_size");
            add("accessor.InsnsSizeInCodeUnits");
        }
    };
    private static List<String> sAllowBlockPkgList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.7
        {
            add("com.vivo.connbase");
        }
    };
    private static List<String> sRescueTypeNameList = new ArrayList<String>() { // from class: com.android.server.am.AppCrashRescueUtil.8
        {
            add(AppCrashRescueUtil.APPCRASH_RESCUE_SWITCH_NAME);
            add(AppCrashRescueUtil.APPCRASH_RESCUE_3PARTY_LIST_NAME);
            add(AppCrashRescueUtil.APPCRASH_RESCUE_NE_TYPE_NAME);
            add(AppCrashRescueUtil.APPCRASH_RESCUE_JE_TYPE_NAME);
            add(AppCrashRescueUtil.APPCRASH_RESCUE_NE_KEYWORD_NAME);
            add(AppCrashRescueUtil.APPCRASH_RESCUE_UPDATE_TIMES_MAX_NAME);
            add(AppCrashRescueUtil.APPCRASH_ODEX_DAMAGE_ERROR_TYPE_NAME);
            add(AppCrashRescueUtil.APPCRASH_ALLOWED_BLOCK_PROCESS_START_PACKAGE);
        }
    };
    private static List<Long> sUndeletedFileDownloadid = new ArrayList();
    private boolean isInitReady = false;
    VivoAppStoreConnection mVivoAppStoreConnection = new VivoAppStoreConnection();
    private HandlerThread mAppErrorThread = new HandlerThread("appcrashRescueTrd");

    AppCrashRescueUtil(Context context, ActivityManagerService service) {
        this.mContext = context;
        this.mService = service;
        this.mAMI = this.mService.mInternal;
        this.mAppErrorThread.start();
        this.mAppErrorHandler = new Handler(this.mAppErrorThread.getLooper());
    }

    public static synchronized AppCrashRescueUtil setInstance(Context context, ActivityManagerService service) {
        if (sInstance == null) {
            sInstance = new AppCrashRescueUtil(context, service);
        }
        return sInstance;
    }

    public void init() {
        if (this.mAppErrorHandler != null) {
            this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() throws XmlPullParserException, IOException {
                    this.f$0.lambda$init$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$0() throws XmlPullParserException, IOException {
        initializeAppcrashRescue();
        registerAppCrashReceiver();
        initializeRescueConfigFile();
        updateRescueConfigFile();
        this.isInitReady = true;
    }

    public boolean initReady() {
        return this.isInitReady;
    }

    public static synchronized AppCrashRescueUtil getInstance() {
        return sInstance;
    }

    private void initializeAppcrashRescue() throws XmlPullParserException, IOException {
        APPCRASH_THREADPOLL = new ThreadPoolExecutor(2, 20, 100L, TimeUnit.MILLISECONDS, new SynchronousQueue());
        this.mDownloadManager = (DownloadManager) this.mContext.getSystemService("download");
        File appcrashFile = new File(Environment.getDataSystemDirectory(), UPDATETIMES_FILE);
        if (!appcrashFile.exists()) {
            VSlog.i(CRASH_TAG, "saveAppcrashSettings: appcrashFile is not exist, create now. file path: " + appcrashFile.getAbsolutePath());
            boolean createResult = false;
            try {
                createResult = appcrashFile.createNewFile();
            } catch (IOException ioe) {
                VSlog.e(CRASH_TAG, "saveAppcrashSettings: ", ioe.fillInStackTrace());
            }
            if (createResult) {
                APPCRASH_SAVING_FILE = new AtomicFile(appcrashFile);
            } else {
                VSlog.d(CRASH_TAG, "create appcrashfile failed.");
            }
        } else {
            VSlog.i(CRASH_TAG, "appcrashFile exists, new atomicFile now.");
            APPCRASH_SAVING_FILE = new AtomicFile(appcrashFile);
            if (appcrashFile.length() != 0) {
                readAppCrashSettings();
            }
        }
        int value = Settings.Secure.getInt(this.mContext.getContentResolver(), IS_DEBUG_MODE_VALUE, 0);
        sIsDebugMode = value == 1;
        this.mDebugModeObserver = new DebugModeObserver();
    }

    private void initializeRescueConfigFile() {
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory == null) {
            VSlog.e(CRASH_TAG, "FrameworkFactory is null.");
            return;
        }
        try {
            sConfigurationManager = vivoFrameworkFactory.getConfigurationManager();
            if (sConfigurationManager == null) {
                VSlog.e(CRASH_TAG, "sConfigurationManager is null.");
            } else {
                sConfigManagerUtil = new ConfigManagerUtil(sConfigurationManager);
                sConfigManagerUtil.getAllStringList();
                sConfigurationSwitchObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.9
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.9.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_SWITCH_NAME);
                            }
                        });
                    }
                };
                sConfiguration3partyListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.10
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.10.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_3PARTY_LIST_NAME);
                            }
                        });
                    }
                };
                sConfigurationNETypeListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.11
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.11.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_NE_TYPE_NAME);
                            }
                        });
                    }
                };
                sConfigurationJETypeListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.12
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.12.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_JE_TYPE_NAME);
                            }
                        });
                    }
                };
                sConfigurationNEKeywordListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.13
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.13.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_NE_KEYWORD_NAME);
                            }
                        });
                    }
                };
                sConfigurationUpdateTimesObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.14
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.14.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_RESCUE_UPDATE_TIMES_MAX_NAME);
                            }
                        });
                    }
                };
                sConfigurationOdexErrTypeListObserver = new ConfigurationObserver() { // from class: com.android.server.am.AppCrashRescueUtil.15
                    public void onConfigChange(String file, String name) {
                        AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.15.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_ODEX_DAMAGE_ERROR_TYPE_NAME);
                            }
                        });
                    }
                };
                sConfigurationAllowedBlockedPkgListObserver = new AnonymousClass16();
                sConfigManagerUtil.registerAllObserver();
            }
        } catch (Exception e) {
            VSlog.e(CRASH_TAG, "catch ex in initializeAppcrashRescue", e.fillInStackTrace());
        }
    }

    /* renamed from: com.android.server.am.AppCrashRescueUtil$16, reason: invalid class name */
    class AnonymousClass16 extends ConfigurationObserver {
        AnonymousClass16() {
        }

        public void onConfigChange(String file, String name) {
            AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$16$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AppCrashRescueUtil.sConfigManagerUtil.updateRescueConfigFileList(AppCrashRescueUtil.APPCRASH_ALLOWED_BLOCK_PROCESS_START_PACKAGE);
                }
            });
        }
    }

    private void updateRescueConfigFile() {
        for (String name : sRescueTypeNameList) {
            sConfigManagerUtil.updateRescueConfigFileList(name);
        }
    }

    private boolean isNeedRescan(ProcessRecord app) {
        String primaryCpuAbi = app.info.primaryCpuAbi;
        String sourceDir = app.info.sourceDir;
        if (sourceDir == null) {
            return false;
        }
        String libPath = sourceDir.substring(0, sourceDir.lastIndexOf("/")) + "/lib";
        File libFile = new File(libPath);
        File libFile64 = new File(libPath + "/arm64");
        File libFile32 = new File(libPath + "/arm");
        VSlog.i(CRASH_TAG, "primaryCpuAbi is: " + primaryCpuAbi + ", libPath path is " + libPath);
        if (libFile.exists()) {
            if (libFile64.exists()) {
                if (!"arm64-v8a".equals(primaryCpuAbi)) {
                    VSlog.e(CRASH_TAG, "abi error:lib is arm64, current abi is " + primaryCpuAbi + ", need rescan.");
                    return true;
                }
            } else if (libFile32.exists() && !"armeabi-v7a".equals(primaryCpuAbi) && !"armeabi".equals(primaryCpuAbi)) {
                VSlog.e(CRASH_TAG, "abi error:lib is arm, current abi is " + primaryCpuAbi + ", need rescan.");
                return true;
            }
        }
        return false;
    }

    private boolean isSystemAppInstall(ProcessRecord app) {
        if (app == null) {
            VSlog.e(CRASH_TAG, "isSystemAppInstall: ProcessRecord is null.");
            return false;
        }
        return app.info.isSystemApp();
    }

    private void forceDeleteOatFile(ProcessRecord app, CrashAppInfo crashappInfo) {
        crashappInfo.currentRescueStatus = 1;
        String pkgName = app.info.packageName;
        try {
            getPackageManagerInternalLocked().forceDeleteOatFile(pkgName);
            VSlog.i(CRASH_TAG, "forceDeleteOatFile successful. pkg name: " + pkgName);
            crashappInfo.currentRescueStatus = 2;
            crashappInfo.exeResult |= 4;
        } catch (Exception e) {
            VSlog.e(CRASH_TAG, "catch ex in forceDeleteOatFile:", e.fillInStackTrace());
            crashappInfo.currentRescueStatus = 3;
            crashappInfo.exeResult |= 8;
        }
    }

    private void requestDownloadLatestApkForCrashedApp(ProcessRecord app, CrashAppInfo appinfo) throws Throwable {
        if (IS_OVERSEA_TYPE) {
            VSlog.w(CRASH_TAG, "not allow download latest apk, handle done.");
            return;
        }
        if (!appinfo.isSystemApp) {
            VSlog.w(CRASH_TAG, "only download latest apk for system app, handle done.");
            return;
        }
        fetchDownloadUrl(appinfo);
        if (appinfo.downloadApkUri == null) {
            VSlog.e(CRASH_TAG, "downloadApkUri is null, return.");
            return;
        }
        String downloadUrl = appinfo.downloadApkUri;
        String apkname = appinfo.packageName + DOWNLOADFILE_IDENTIFICATION + appinfo.updateAppTimes + Dmgen.APK_FILE_EXTENSION;
        if (localDownloadDirectory == null) {
            Environment.UserEnvironment ue = new Environment.UserEnvironment(UserHandle.myUserId());
            localDownloadDirectory = ue.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getPath();
        }
        File downloadedFile = new File(localDownloadDirectory, apkname);
        Uri localUri = Uri.fromFile(downloadedFile);
        appinfo.apkAbsolutePath = localUri.getPath();
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(downloadUrl));
        VSlog.i(CRASH_TAG, "localUri is " + localUri.getPath());
        request.setDestinationUri(localUri);
        request.setTitle("DownloadManager");
        request.setDescription("downloading " + appinfo.packageName);
        request.setAllowedNetworkTypes(2);
        request.setVisibleInDownloadsUi(false);
        request.setShowRunningNotification(false);
        if (this.mDownloadManager != null) {
            try {
                appinfo.downloadId = this.mDownloadManager.enqueue(request);
                VSlog.i(CRASH_TAG, "download task enqueue, downloadId: " + appinfo.downloadId);
                appinfo.currentRescueStatus = 5;
                saveAppcrashSettings();
            } catch (Exception e) {
                VSlog.e(CRASH_TAG, "Failed to enqueue download request");
                appinfo.currentRescueStatus = 7;
            }
        }
    }

    private boolean isApkUnderDataPath(CrashAppInfo appinfo, ProcessRecord processRecord) {
        String filePath = processRecord.info.sourceDir;
        VSlog.i(CRASH_TAG, "filePath:" + filePath);
        String[] paths = filePath.split("/");
        return paths != null && paths.length >= 3 && "data".equals(paths[1]) && "app".equals(paths[2]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindVivoAppstore() throws InterruptedException {
        if (IS_OVERSEA_TYPE) {
            VSlog.w(CRASH_TAG, "oversea type, won't bind appstore.");
            return;
        }
        Intent intent = new Intent();
        intent.setAction("com.bbk.appstore.frameworkassist.IFrameworkAssistAidlInterface");
        intent.setPackage("com.bbk.appstore");
        VSlog.i(CRASH_TAG, "start to bind vivoAppstore.");
        int delayTime = SystemProperties.getInt("sys.crashRescue.delaytime", 1);
        if (delayTime != 0) {
            try {
                Thread.sleep(delayTime * 1000);
            } catch (Exception e) {
                VSlog.e(CRASH_TAG, "catch ex in bindVivoAppstore.");
            }
        }
        this.mContext.bindService(intent, this.mVivoAppStoreConnection, 1);
    }

    public void noteAppKilled(String packageName, String processName, int reasonCode) {
        CrashAppInfo info;
        if (reasonCode != 4 && reasonCode != 5 && reasonCode != 7 && (info = crashAppInfoMap.get(packageName)) != null && info.processRecord != null && info.processRecord.processName.equals(processName) && hasBeenRescued(info) && !info.alreadyReported) {
            long checkTime = Math.min(info.averageAliveDuration * 2, ActivityManagerConstants.MIN_CRASH_INTERVAL);
            if (LOGDEBUG) {
                VSlog.d(CRASH_TAG, "rescue status = " + info.currentRescueStatus + " duration during start = " + (SystemClock.elapsedRealtime() - info.processNewStartTime) + " checkTime = " + checkTime);
            }
            if (SystemClock.elapsedRealtime() - info.processNewStartTime > checkTime) {
                info.exeResult |= Integer.MIN_VALUE;
            } else {
                info.exeResult &= Integer.MAX_VALUE;
            }
            this.mAppErrorHandler.removeMessages(101, info.packageName);
            info.report();
        }
    }

    private class VivoAppStoreConnection implements ServiceConnection {
        private VivoAppStoreConnection() {
        }

        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) throws RemoteException {
            VSlog.i(AppCrashRescueUtil.CRASH_TAG, "appstore connected.");
            AppCrashRescueUtil.sVivoAppStoreProxy = IFrameworkAssistAidlInterface.Stub.asInterface(service);
            VivoAppStoreDeathRecipient vivoAppStoreDeathRecipient = AppCrashRescueUtil.this.new VivoAppStoreDeathRecipient(name);
            try {
                service.linkToDeath(vivoAppStoreDeathRecipient, 0);
            } catch (Exception e) {
                VSlog.e(AppCrashRescueUtil.CRASH_TAG, "catch ex in linkToDeath", e.fillInStackTrace());
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            VSlog.i(AppCrashRescueUtil.CRASH_TAG, "appstore disconnected.");
        }
    }

    private class VivoAppStoreDeathRecipient implements IBinder.DeathRecipient {
        private final ComponentName mComponentName;

        VivoAppStoreDeathRecipient(ComponentName name) {
            this.mComponentName = name;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() throws InterruptedException {
            VSlog.e(AppCrashRescueUtil.CRASH_TAG, "vivo appstore service died, componet name: " + this.mComponentName + ", retry to bind it.");
            if (AppCrashRescueUtil.sVivoAppStoreProxy != null) {
                AppCrashRescueUtil.sVivoAppStoreProxy.asBinder().unlinkToDeath(this, 0);
            }
            AppCrashRescueUtil.sVivoAppStoreProxy = null;
            AppCrashRescueUtil.this.bindVivoAppstore();
        }
    }

    private void installPkgByPms(CrashAppInfo appInfo) {
        VSlog.d(CRASH_TAG, "installPkgByPms pkg = " + appInfo.packageName + " path = " + appInfo.processRecord.info.sourceDir);
        appInfo.currentRescueStatus = 13;
        ArrayList<String> originApkPath = new ArrayList<>();
        if (appInfo.processRecord.info.splitSourceDirs != null && appInfo.processRecord.info.splitSourceDirs.length > 0) {
            originApkPath.addAll(Arrays.asList(appInfo.processRecord.info.splitSourceDirs));
        } else {
            originApkPath.add(appInfo.processRecord.info.sourceDir);
        }
        int result = getPackageManagerInternalLocked().reinstallOriginApk(originApkPath);
        if (result == 0) {
            VSlog.d(CRASH_TAG, "installPkgByPms succeed");
            appInfo.currentRescueStatus = 14;
            appInfo.exeResult |= 16384;
        } else {
            VSlog.d(CRASH_TAG, "installPkgByPms failed");
            appInfo.currentRescueStatus = 15;
            appInfo.exeResult |= 32768;
        }
    }

    private void installPkgByStore(CrashAppInfo appinfo, boolean isUpdateApp, ProcessRecord processRecord) {
        if (sVivoAppStoreProxy != null) {
            if (isUpdateApp) {
                appinfo.currentRescueStatus = 9;
            } else {
                if (processRecord != null) {
                    appinfo.apkAbsolutePath = processRecord.info.sourceDir;
                }
                appinfo.currentRescueStatus = 13;
            }
            VSlog.i(CRASH_TAG, "appstore install start, apk path is: " + appinfo.apkAbsolutePath + ", isUpdateApp: " + isUpdateApp);
            try {
                int installResult = sVivoAppStoreProxy.assist(appinfo.apkAbsolutePath, false);
                VSlog.i(CRASH_TAG, "appstore install result: " + installResult);
                if (isUpdateApp) {
                    appinfo.updateAppTimes++;
                    if (installResult == 1) {
                        appinfo.currentRescueStatus = 10;
                        appinfo.exeResult |= 1024;
                    } else {
                        appinfo.currentRescueStatus = 11;
                        appinfo.exeResult |= 2048;
                    }
                    this.mDownloadManager.remove(appinfo.downloadId);
                    appinfo.downloadId = 0L;
                    saveAppcrashSettings();
                    return;
                }
                if (installResult == 1) {
                    appinfo.currentRescueStatus = 14;
                    appinfo.exeResult |= 16384;
                    return;
                } else {
                    appinfo.currentRescueStatus = 15;
                    appinfo.exeResult |= 32768;
                    return;
                }
            } catch (Exception e) {
                VSlog.e(CRASH_TAG, "catch ex in appstore.assit. ", e);
                if (isUpdateApp) {
                    appinfo.currentRescueStatus = 8;
                    return;
                } else {
                    appinfo.currentRescueStatus = 12;
                    return;
                }
            }
        }
        VSlog.e(CRASH_TAG, "appstore proxy is null, can't install by it.");
        if (isUpdateApp) {
            appinfo.currentRescueStatus = 18;
        } else {
            appinfo.currentRescueStatus = 19;
        }
    }

    private void parseDownloadUrl(String json, CrashAppInfo appinfo) throws JSONException {
        if (TextUtils.isEmpty(json)) {
            VSlog.e(CRASH_TAG, "parseDownloadUrl but json is null, return.");
            return;
        }
        try {
            JSONObject mainJson = new JSONObject(json);
            try {
                JSONArray jsonArray = mainJson.getJSONArray(LcmContext.LCM_JSON_VALUE_OBJ);
                try {
                    JSONObject urlJson = jsonArray.getJSONObject(0);
                    if (urlJson != null) {
                        try {
                            String downloadUrl = urlJson.getString("downloadURL");
                            VSlog.i(CRASH_TAG, "parse downloadUrl is " + downloadUrl);
                            if (TextUtils.isEmpty(downloadUrl)) {
                                VSlog.v(CRASH_TAG, "parse downloadUrl failed.");
                                return;
                            } else {
                                appinfo.downloadApkUri = downloadUrl;
                                return;
                            }
                        } catch (Exception e) {
                            VSlog.v(CRASH_TAG, "parse downloadUrl err," + e.getMessage());
                            return;
                        }
                    }
                    VSlog.e(CRASH_TAG, "urlJson is null, return.");
                } catch (Exception e2) {
                    VSlog.e(CRASH_TAG, "parse urlJson err," + e2.getMessage());
                }
            } catch (Exception e3) {
                VSlog.e(CRASH_TAG, "parse jsonArray err," + e3.getMessage());
            }
        } catch (Exception e4) {
            VSlog.e(CRASH_TAG, "parse mainJson err," + e4.getMessage());
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:58:0x0136  */
    /* JADX WARN: Removed duplicated region for block: B:60:0x012d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:72:? A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void fetchDownloadUrl(com.android.server.am.AppCrashRescueUtil.CrashAppInfo r18) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 314
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.AppCrashRescueUtil.fetchDownloadUrl(com.android.server.am.AppCrashRescueUtil$CrashAppInfo):void");
    }

    private void refreshCrashAppInfo(ProcessRecord app) {
        String pkgName = app.info.packageName;
        if (!crashAppInfoMap.containsKey(pkgName)) {
            createCrashAppInfo(app);
            return;
        }
        CrashAppInfo appinfo = crashAppInfoMap.get(pkgName);
        if (appinfo.processRecord == null) {
            appinfo.processRecord = app;
            appinfo.packageName = app.info.packageName;
            appinfo.isSystemApp = isSystemAppInstall(app);
            appinfo.isPersistentProcess = app.isPersistent();
            appinfo.hasNoActivityComponent = sIsDebugMode || notContainActivityComponent(app);
            appinfo.averageAliveDuration = (((appinfo.averageAliveDuration * appinfo.appCrashCount) + SystemClock.uptimeMillis()) - app.getStartUptime()) / (appinfo.appCrashCount + 1);
            crashAppInfoMap.put(pkgName, appinfo);
            return;
        }
        updateCrashAppInfo(app);
    }

    public void handleAppCrashTooMuch(final ProcessRecord app, final HashMap<String, String> map) {
        String pkgName = app.info.packageName;
        if (app.userId != 0) {
            VSlog.w(CRASH_TAG, "pkgname: " + pkgName + ", userid: " + app.userId + ", we won't handle appcrash for it.");
            return;
        }
        refreshCrashAppInfo(app);
        final CrashAppInfo currentCrashAppInfo = crashAppInfoMap.get(pkgName);
        if (APPCRASH_THREADPOLL != null) {
            Runnable appCrashRunnable = new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.17
                @Override // java.lang.Runnable
                public void run() throws Throwable {
                    AppCrashRescueUtil.this.handleAppCrashTooMuchInThreadPool(app, map, currentCrashAppInfo);
                }
            };
            APPCRASH_THREADPOLL.execute(appCrashRunnable);
        } else {
            VSlog.e(CRASH_TAG, "APPCRASH_THREADPOLL is null!");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: unBindAppStoreService, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$unBindAppStoreService$1(final String pkg) {
        if (sVivoAppStoreProxy != null) {
            CrashAppInfo info = crashAppInfoMap.get(pkg);
            if (info != null && (info.currentRescueStatus == 9 || info.currentRescueStatus == 13)) {
                Message newRequest = this.mAppErrorHandler.obtainMessage(100);
                newRequest.setCallback(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$unBindAppStoreService$1(pkg);
                    }
                });
                this.mAppErrorHandler.sendMessageDelayed(newRequest, ActivityManagerConstants.MIN_CRASH_INTERVAL * 2);
            } else {
                VSlog.e(CRASH_TAG, "unbind app store service");
                this.mContext.unbindService(this.mVivoAppStoreConnection);
                sVivoAppStoreProxy = null;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAppCrashTooMuchInThreadPool(ProcessRecord app, HashMap<String, String> map, CrashAppInfo currentCrashAppInfo) throws Throwable {
        String pkgName = app.info.packageName;
        if (currentCrashAppInfo != null) {
            currentCrashAppInfo.appCrashCount++;
            long timeDiff = SystemClock.elapsedRealtime() - currentCrashAppInfo.appcrashTimeMills;
            String exType = map.get("shortMsg");
            String exMsg = map.get("longMsg");
            String exStackTrace = map.get("stackTrace");
            currentCrashAppInfo.exceptionType = exType;
            currentCrashAppInfo.exceptionMsg = exMsg;
            currentCrashAppInfo.exceptionStacktrace = exStackTrace;
            currentCrashAppInfo.crashWhenStartup = isCrashWhenStartup(currentCrashAppInfo.exceptionStacktrace, currentCrashAppInfo.processNewStartTime);
            currentCrashAppInfo.appcrashTimeMills = SystemClock.elapsedRealtime();
            if (currentCrashAppInfo.appCrashCount == 1) {
                currentCrashAppInfo.frequentlyCrashTimes = 1;
                rescanAbiCheck(currentCrashAppInfo, app);
                VSlog.i(CRASH_TAG, "first crash, ex type is " + exType + ", ex msg is " + exMsg + ", just do checkAbiCheck.");
                return;
            }
            if (shouldHandleRescue(pkgName, timeDiff, currentCrashAppInfo, exType, exMsg, exStackTrace)) {
                if (currentCrashAppInfo.currentRescueStatus >= 4 && currentCrashAppInfo.currentRescueStatus <= 6) {
                    downloadApkStatusCheck(currentCrashAppInfo.downloadId, false);
                }
                if (currentCrashAppInfo.appCrashCount > 2 && !IS_OVERSEA_TYPE) {
                    if (sVivoAppStoreProxy == null) {
                        bindVivoAppstore();
                    }
                    final String packageName = currentCrashAppInfo.packageName;
                    if (this.mAppErrorHandler.hasMessages(100)) {
                        this.mAppErrorHandler.removeMessages(100);
                    }
                    Message requestUnbind = this.mAppErrorHandler.obtainMessage(100);
                    requestUnbind.setCallback(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$handleAppCrashTooMuchInThreadPool$2(packageName);
                        }
                    });
                    this.mAppErrorHandler.sendMessageDelayed(requestUnbind, ActivityManagerConstants.MIN_CRASH_INTERVAL * 2);
                }
                int currentState = currentCrashAppInfo.currentRescueStatus;
                VSlog.w(CRASH_TAG, "handle appcrash now! current rescue status: " + currentCrashAppInfo.currentRescueStatus);
                switch (currentCrashAppInfo.currentRescueStatus) {
                    case 0:
                        forceDeleteOatFile(app, currentCrashAppInfo);
                        break;
                    case 1:
                        VSlog.i(CRASH_TAG, "wait for delete dex done.");
                        break;
                    case 2:
                    case 3:
                        if (isApkUnderDataPath(currentCrashAppInfo, app)) {
                            installPkgByPms(currentCrashAppInfo);
                            break;
                        } else {
                            requestDownloadLatestApkForCrashedApp(app, currentCrashAppInfo);
                            break;
                        }
                    case 5:
                        VSlog.i(CRASH_TAG, "wait for downloading apk done.");
                        break;
                    case 6:
                        VSlog.i(CRASH_TAG, "download apk success!");
                        break;
                    case 7:
                        VSlog.i(CRASH_TAG, "download apk failed!");
                        break;
                    case 8:
                        VSlog.i(CRASH_TAG, "reinstall frash apk produces an ex, try again!");
                        installPkgByStore(currentCrashAppInfo, true, null);
                        break;
                    case 9:
                        VSlog.i(CRASH_TAG, "wait for reinstall fresh apk done.");
                        break;
                    case 10:
                        VSlog.i(CRASH_TAG, "Already handle done!");
                        break;
                    case 11:
                        VSlog.i(CRASH_TAG, "reinstall fresh apk failed!");
                        break;
                    case 12:
                        VSlog.i(CRASH_TAG, "install original apk produces an ex, try again!");
                        installPkgByStore(currentCrashAppInfo, false, app);
                        break;
                    case 13:
                        VSlog.i(CRASH_TAG, "wait for install orignal apk done.");
                        break;
                    case 14:
                        VSlog.i(CRASH_TAG, "install original apk done but still crash.");
                        requestDownloadLatestApkForCrashedApp(app, currentCrashAppInfo);
                        break;
                    case 15:
                        VSlog.i(CRASH_TAG, "install original apk failed.");
                        requestDownloadLatestApkForCrashedApp(app, currentCrashAppInfo);
                        break;
                    case 18:
                        VSlog.i(CRASH_TAG, "reinstall frash apk met appstore err, try again!");
                        installPkgByStore(currentCrashAppInfo, true, null);
                        break;
                    case 19:
                        VSlog.i(CRASH_TAG, "install orignal apk met appstore err, try again!");
                        installPkgByStore(currentCrashAppInfo, false, app);
                        break;
                }
                scheduleCheckRescueResultOrFailed(currentCrashAppInfo, currentState);
                return;
            }
            handlePersistentOrSystemAppCrash(currentCrashAppInfo);
        }
    }

    private void scheduleCheckRescueResultOrFailed(final CrashAppInfo currentCrashAppInfo, int currentState) {
        if (currentState != currentCrashAppInfo.currentRescueStatus) {
            if (LOGDEBUG) {
                VSlog.d(CRASH_TAG, "schedule check rescue result for " + currentCrashAppInfo.packageName + " current status " + currentCrashAppInfo.currentRescueStatus);
            }
            if (this.mAppErrorHandler.hasMessages(101, currentCrashAppInfo)) {
                this.mAppErrorHandler.removeMessages(101, currentCrashAppInfo);
            }
            Message checkRescueResult = this.mAppErrorHandler.obtainMessage(101, currentCrashAppInfo);
            checkRescueResult.setCallback(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$scheduleCheckRescueResultOrFailed$3(currentCrashAppInfo);
                }
            });
            this.mAppErrorHandler.sendMessageDelayed(checkRescueResult, ActivityManagerConstants.MIN_CRASH_INTERVAL + 500);
            return;
        }
        if (currentCrashAppInfo.currentRescueStatus != 1 && currentCrashAppInfo.currentRescueStatus != 13 && currentCrashAppInfo.currentRescueStatus != 5 && currentCrashAppInfo.currentRescueStatus != 9) {
            handlePersistentOrSystemAppCrash(currentCrashAppInfo);
            this.mAppErrorHandler.removeMessages(101, currentCrashAppInfo);
            currentCrashAppInfo.exeResult &= Integer.MAX_VALUE;
            currentCrashAppInfo.report();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleCheckRescueResultOrFailed$3(CrashAppInfo currentCrashAppInfo) {
        checkRescueResult(currentCrashAppInfo, false);
    }

    private boolean shouldHandleRescue(String pkgName, long timeInterval, CrashAppInfo appinfo, String extype, String exmsg, String exStacktrace) {
        boolean result = false;
        boolean allowRescueCrashType = allowRescueCurCrashType(extype, exmsg, exStacktrace, appinfo);
        int updateAppTimes = appinfo.updateAppTimes;
        if (sIsDebugMode) {
            result = true;
            VSlog.w(CRASH_TAG, "NOTICE:appcrash rescue debug mode open!");
            allowRescueCrashType = true;
            appinfo.frequentlyCrashTimes++;
        } else if (timeInterval < ActivityManagerConstants.MIN_CRASH_INTERVAL || appinfo.crashWhenStartup) {
            appinfo.frequentlyCrashTimes++;
            result = allowRescueCrashType && updateAppTimes <= sUpdateTimesMax;
        } else {
            if (LOGDEBUG) {
                VSlog.d(CRASH_TAG, appinfo.packageName + " doesn't crash frequently, reset times");
            }
            appinfo.frequentlyCrashTimes = 1;
        }
        VSlog.i(CRASH_TAG, "===>pkgName: " + pkgName + ", current status: " + appinfo.currentRescueStatus + ", isSystemApp: " + appinfo.isSystemApp + "\n allowRescueCurCrashType: " + allowRescueCrashType + ", ex type: " + extype + "\n ex msg is " + exmsg + ", crash count: " + appinfo.appCrashCount + ", updateAppTimes: " + updateAppTimes + ", timeDiff: " + timeInterval);
        return result;
    }

    private void handlePersistentOrSystemAppCrash(CrashAppInfo appToCheck) {
        if ((sAllowBlockPkgList.contains(appToCheck.packageName) || ((appToCheck.isPersistentProcess || appToCheck.isSystemApp) && appToCheck.crashWhenStartup && appToCheck.hasNoActivityComponent && notSystemUID(appToCheck) && notPlatformApp(appToCheck))) && appToCheck.frequentlyCrashTimes > 20) {
            VSlog.e(CRASH_TAG, "system application " + appToCheck.packageName + " crash too frequently and cannot be rescued, blocking startup");
            appToCheck.shouldBlockStartProcess = true;
        }
    }

    private boolean notSystemUID(CrashAppInfo appToCheck) {
        int uid = -1;
        if (appToCheck.processRecord != null) {
            uid = appToCheck.processRecord.info.uid;
        }
        return (uid == -1 || uid == Process.myUid() || uid == 1001 || uid == 2000 || uid == 0) ? false : true;
    }

    private boolean notPlatformApp(CrashAppInfo appToCheck) {
        return (appToCheck.packageName.contains(".mtk.") || appToCheck.packageName.contains(".mediatek.") || appToCheck.packageName.contains(".qualcomm.") || appToCheck.packageName.contains(".qti.") || appToCheck.packageName.contains(".samsung.")) ? false : true;
    }

    public void onPackageStatusChanged(String packageName, boolean fromClearData) {
        CrashAppInfo info = crashAppInfoMap.get(packageName);
        if (fromClearData || (info != null && info.shouldBlockStartProcess)) {
            crashAppInfoMap.remove(packageName);
        }
        if (info != null && info.shouldBlockStartProcess && info.isPersistentProcess) {
            if (LOGDEBUG) {
                VSlog.d(CRASH_TAG, packageName + " state changed, restarting persistent process");
            }
            this.mAMI.restartPersistentProcessByRescue(info.processRecord.info);
        }
    }

    private final class DebugModeObserver extends ContentObserver {
        private final Uri isDebugModeUri;

        public DebugModeObserver() {
            super(AppCrashRescueUtil.this.mAppErrorHandler);
            this.isDebugModeUri = Settings.Secure.getUriFor(AppCrashRescueUtil.IS_DEBUG_MODE_VALUE);
            ContentResolver resolver = AppCrashRescueUtil.this.mContext.getContentResolver();
            resolver.registerContentObserver(this.isDebugModeUri, false, this, 0);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.DebugModeObserver.1
                @Override // java.lang.Runnable
                public void run() {
                    int value = Settings.Secure.getInt(AppCrashRescueUtil.this.mContext.getContentResolver(), AppCrashRescueUtil.IS_DEBUG_MODE_VALUE, 0);
                    VSlog.w(AppCrashRescueUtil.CRASH_TAG, "IS_DEBUG_MODE_VALUE:" + value);
                    if (value == 1) {
                        AppCrashRescueUtil.sIsDebugMode = true;
                    } else {
                        AppCrashRescueUtil.sIsDebugMode = false;
                    }
                }
            });
        }
    }

    private void saveAppcrashSettings() {
        synchronized (APPCRASHLOCK) {
            if (APPCRASH_SAVING_FILE != null) {
                FileOutputStream fos = null;
                try {
                    fos = APPCRASH_SAVING_FILE.startWrite();
                    XmlSerializer serializer = Xml.newSerializer();
                    serializer.setOutput(fos, StandardCharsets.UTF_8.name());
                    serializer.startDocument(null, true);
                    serializer.startTag(null, APPRESCUERECORD_TAG);
                    for (Map.Entry<String, CrashAppInfo> entry : crashAppInfoMap.entrySet()) {
                        serializer.startTag(null, RESCUEAPPINFO_TAG);
                        serializer.startTag(null, APPINFO_TAG);
                        String info = entry.getValue().packageName + "_" + entry.getValue().updateAppTimes + "_" + entry.getValue().downloadId;
                        VSlog.i(CRASH_TAG, "saveAppcrashSettings info is " + info);
                        serializer.text(info);
                        serializer.endTag(null, APPINFO_TAG);
                        serializer.endTag(null, RESCUEAPPINFO_TAG);
                    }
                    serializer.endTag(null, APPRESCUERECORD_TAG);
                    serializer.endDocument();
                    APPCRASH_SAVING_FILE.finishWrite(fos);
                } catch (IOException e) {
                    if (fos != null) {
                        APPCRASH_SAVING_FILE.failWrite(fos);
                    }
                    VSlog.e(CRASH_TAG, "saveAppcrashSettings ex", e.fillInStackTrace());
                }
            } else {
                VSlog.e(CRASH_TAG, "saveAppcrashSettings: APPCRASH_SAVING_FILE is null");
            }
        }
    }

    private void readAppCrashSettings() throws XmlPullParserException, IOException {
        File appcrashFile;
        FileInputStream fis = null;
        try {
            appcrashFile = new File(Environment.getDataSystemDirectory(), UPDATETIMES_FILE);
        } catch (Exception e) {
            VSlog.e(CRASH_TAG, "readAppCrashSettings: catch ex:", e.fillInStackTrace());
        }
        if (!appcrashFile.exists()) {
            VSlog.e(CRASH_TAG, "appcrashFile is not exist, we can't read it.");
            return;
        }
        fis = new FileInputStream(appcrashFile);
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(fis, StandardCharsets.UTF_8.name());
        for (int eventType = parser.getEventType(); eventType != 1; eventType = parser.next()) {
            String tagName = parser.getName();
            switch (eventType) {
                case 2:
                    if (APPINFO_TAG.equals(tagName)) {
                        String tempStr = parser.nextText();
                        String[] tempStrArr = tempStr.split("_");
                        if (tempStr != null && tempStrArr.length == 3) {
                            CrashAppInfo crashInfoTemp = new CrashAppInfo();
                            crashInfoTemp.updateAppTimes = Integer.parseInt(tempStrArr[1]);
                            crashInfoTemp.downloadId = Integer.parseInt(tempStrArr[2]);
                            crashInfoTemp.packageName = tempStrArr[0];
                            crashAppInfoMap.put(tempStrArr[0], crashInfoTemp);
                            if (crashInfoTemp.downloadId != 0) {
                                sUndeletedFileDownloadid.add(Long.valueOf(crashInfoTemp.downloadId));
                                break;
                            }
                        }
                    }
                    break;
            }
        }
        if (fis != null) {
            try {
                fis.close();
            } catch (IOException e2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class ConfigManagerUtil {
        private AbsConfigurationManager mConfigManager;

        public ConfigManagerUtil(AbsConfigurationManager configManager) {
            this.mConfigManager = configManager;
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:31:0x008b  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void getAllStringList() {
            /*
                r5 = this;
                java.util.List r0 = com.android.server.am.AppCrashRescueUtil.m157$$Nest$sfgetsRescueTypeNameList()
                int r0 = r0.size()
                r1 = 0
            L9:
                if (r1 >= r0) goto Le6
                java.util.List r2 = com.android.server.am.AppCrashRescueUtil.m157$$Nest$sfgetsRescueTypeNameList()
                java.lang.Object r2 = r2.get(r1)
                java.lang.String r2 = (java.lang.String) r2
                java.lang.StringBuilder r3 = new java.lang.StringBuilder
                r3.<init>()
                java.lang.String r4 = "getAllStringList: typeName: "
                java.lang.StringBuilder r3 = r3.append(r4)
                java.lang.StringBuilder r3 = r3.append(r2)
                java.lang.String r3 = r3.toString()
                java.lang.String r4 = "AppCrashRescue"
                vivo.util.VSlog.i(r4, r3)
                int r3 = r2.hashCode()
                switch(r3) {
                    case -1726003266: goto L80;
                    case -762107039: goto L75;
                    case -416590603: goto L6a;
                    case 77070059: goto L5f;
                    case 1216382829: goto L55;
                    case 1576225894: goto L4b;
                    case 1824011458: goto L40;
                    case 2117902659: goto L36;
                    default: goto L35;
                }
            L35:
                goto L8b
            L36:
                java.lang.String r3 = "allowed_block_pkg"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 7
                goto L8c
            L40:
                java.lang.String r3 = "ne_type"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 2
                goto L8c
            L4b:
                java.lang.String r3 = "allow_thirdparty_app_list"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 1
                goto L8c
            L55:
                java.lang.String r3 = "appcrash_switch"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 0
                goto L8c
            L5f:
                java.lang.String r3 = "odex_err_type"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 6
                goto L8c
            L6a:
                java.lang.String r3 = "update_times_max"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 5
                goto L8c
            L75:
                java.lang.String r3 = "ne_keyword"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 4
                goto L8c
            L80:
                java.lang.String r3 = "je_type"
                boolean r3 = r2.equals(r3)
                if (r3 == 0) goto L35
                r3 = 3
                goto L8c
            L8b:
                r3 = -1
            L8c:
                java.lang.String r4 = "/data/bbkcore/AppcrashRescue_config_1.0.xml"
                switch(r3) {
                    case 0: goto Ld8;
                    case 1: goto Lce;
                    case 2: goto Lc4;
                    case 3: goto Lba;
                    case 4: goto Lb0;
                    case 5: goto La6;
                    case 6: goto L9c;
                    case 7: goto L92;
                    default: goto L91;
                }
            L91:
                goto Le2
            L92:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m164$$Nest$sfputsAllowedBlockedPkgStringList(r3)
                goto Le2
            L9c:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m166$$Nest$sfputsDexFileDamageErrorTypeStringList(r3)
                goto Le2
            La6:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m178$$Nest$sfputsRescueUpdateTimeStringList(r3)
                goto Le2
            Lb0:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m173$$Nest$sfputsRescueNEKeywordStringList(r3)
                goto Le2
            Lba:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m171$$Nest$sfputsRescueJETypeStringList(r3)
                goto Le2
            Lc4:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m175$$Nest$sfputsRescueNETypeStringList(r3)
                goto Le2
            Lce:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m169$$Nest$sfputsRescue3partyAppStringList(r3)
                goto Le2
            Ld8:
                vivo.app.configuration.AbsConfigurationManager r3 = r5.mConfigManager
                vivo.app.configuration.StringList r3 = r3.getStringList(r4, r2)
                com.android.server.am.AppCrashRescueUtil.m177$$Nest$sfputsRescueSwitchStringList(r3)
            Le2:
                int r1 = r1 + 1
                goto L9
            Le6:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.AppCrashRescueUtil.ConfigManagerUtil.getAllStringList():void");
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:31:0x008b  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void registerAllObserver() {
            /*
                Method dump skipped, instructions count: 316
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.AppCrashRescueUtil.ConfigManagerUtil.registerAllObserver():void");
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:31:0x0061  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void updateRescueConfigFileList(java.lang.String r8) {
            /*
                Method dump skipped, instructions count: 990
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.AppCrashRescueUtil.ConfigManagerUtil.updateRescueConfigFileList(java.lang.String):void");
        }

        private void logList(String typeName, List<String> listToLog) {
            if (listToLog == null) {
                VSlog.i(AppCrashRescueUtil.CRASH_TAG, "allow " + typeName + ": null.");
                return;
            }
            for (String values : listToLog) {
                VSlog.i(AppCrashRescueUtil.CRASH_TAG, "allow " + typeName + ": " + values);
            }
        }
    }

    static class CrashAppInfo extends FwNpsStatsInfo {
        private static final int EXCEPTION_TYPE = 1201;
        private static final int MAX_FETCH_DOWNLOAD_URL_TIME = 3;
        private static final int SUB_TYPE = 13;
        private static final int VERSION = 3;
        boolean additionalRescueForNE;
        String apkAbsolutePath;
        int appCrashCount;
        long appcrashTimeMills;
        long averageAliveDuration;
        boolean crashWhenStartup;
        int currentRescueStatus;
        String downloadApkUri;
        long downloadId;
        String exceptionMsg;
        String exceptionStacktrace;
        String exceptionType;
        int exeResult;
        int frequentlyCrashTimes;
        boolean hasNoActivityComponent;
        boolean isPersistentProcess;
        boolean isSystemApp;
        String packageName;
        long processNewStartTime;
        ProcessRecord processRecord;
        boolean shouldBlockStartProcess;
        int updateAppTimes;
        boolean alreadyReported = false;
        int fetchDownloadUrlTimes = 0;

        public CrashAppInfo() {
            this.mVersion = 3;
            this.mExceptionSubType = 13;
            this.mExceptionType = EXCEPTION_TYPE;
        }

        @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
        protected void appendPrivateInfo(JSONObject jsonObject) throws JSONException {
            jsonObject.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, this.packageName);
            jsonObject.put("isSystemApp", this.isSystemApp);
            jsonObject.put("exType", this.exceptionType);
            jsonObject.put("exMsg", this.exceptionMsg);
            jsonObject.put("updateTimes", this.updateAppTimes);
            jsonObject.put("crashCount", this.appCrashCount);
            jsonObject.put("processStartBlocked", this.shouldBlockStartProcess);
            if (this.shouldBlockStartProcess) {
                this.exeResult &= Integer.MAX_VALUE;
            }
            String exeResult = this.additionalRescueForNE ? "ADDITIONAL_RESCUE|" : "";
            jsonObject.put("exeResult", exeResult + getExeResultString());
        }

        private String getExeResultString() {
            int valueLeft;
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 32 && (valueLeft = this.exeResult >> i) != 0; i++) {
                boolean tempRes = (valueLeft & 1) == 1;
                if (tempRes) {
                    if (builder.length() > 0) {
                        builder.append("|");
                    }
                    switch (i) {
                        case 2:
                            builder.append("DELETEDEX_DONE");
                            break;
                        case 3:
                            builder.append("DELETEDEX_FAIL");
                            break;
                        case 4:
                        case 5:
                        case 8:
                        case 9:
                        case 12:
                        case 13:
                        default:
                            builder.append("RESCUE_SUCCEED");
                            break;
                        case 6:
                            builder.append("DOWNLOADAPK_DONE");
                            break;
                        case 7:
                            builder.append("DOWNLOADAPK_FAIL");
                            break;
                        case 10:
                            builder.append("REINSTALL_DONE");
                            break;
                        case 11:
                            builder.append("REINSTALL_FAIL");
                            break;
                        case 14:
                            builder.append("INSTALLORIAPK_DONE");
                            break;
                        case 15:
                            builder.append("INSTALLORIAPK_FAIL");
                            break;
                        case 16:
                            builder.append("RESCANABI_DONE");
                            break;
                        case 17:
                            builder.append("RESCANABI_FAIL");
                            break;
                    }
                }
            }
            return builder.toString();
        }

        @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
        public void report() {
            if (!this.alreadyReported) {
                super.report();
                this.alreadyReported = true;
            }
        }

        @Override // com.vivo.services.nps.statistics.FwNpsStatsInfo
        public String toString() {
            return getClass().getSimpleName() + ", pkgName:" + this.packageName + ", isSystemApp:" + this.isSystemApp + ", exType:" + this.exceptionType + ", exMsg:" + this.exceptionMsg + ", updateTimes:" + this.updateAppTimes + ", processStartBlocked:" + this.shouldBlockStartProcess + ", frequentlyCrashTimes:" + this.frequentlyCrashTimes + ", exeResult:" + getExeResultString();
        }
    }

    private void createCrashAppInfo(ProcessRecord app) {
        CrashAppInfo appInfo = new CrashAppInfo();
        appInfo.processRecord = app;
        appInfo.packageName = app.info.packageName;
        appInfo.isSystemApp = isSystemAppInstall(app);
        appInfo.isPersistentProcess = app.isPersistent();
        appInfo.hasNoActivityComponent = sIsDebugMode || notContainActivityComponent(app);
        appInfo.averageAliveDuration = SystemClock.uptimeMillis() - app.getStartUptime();
        crashAppInfoMap.put(appInfo.packageName, appInfo);
        VSlog.i(CRASH_TAG, "New package: " + app.info.packageName + " appCrashCount: 1, updateAppTimes: " + appInfo.updateAppTimes + " isPersistentProcess: " + appInfo.isPersistentProcess);
    }

    private boolean isCrashWhenStartup(String stackTrace, long startTime) {
        return (!TextUtils.isEmpty(stackTrace) && stackTrace.contains("handleBindApplication")) || SystemClock.uptimeMillis() - startTime < 3000;
    }

    private boolean notContainActivityComponent(ProcessRecord app) {
        PackageInfo info = getPackageManagerInternalLocked().getPackageInfo(app.info.packageName, 1L, 1000, 0);
        boolean notContainActivityComponent = info != null && (info.activities == null || info.activities.length == 0);
        if (LOGDEBUG && notContainActivityComponent) {
            VSlog.d(CRASH_TAG, app.info.packageName + " does not contains any activity component");
        }
        return notContainActivityComponent;
    }

    public boolean shouldBlockProcessStartUp(String packageName, String processName, boolean willStart) {
        final CrashAppInfo info;
        boolean result = false;
        if (crashAppInfoMap.containsKey(packageName) && willStart && (info = crashAppInfoMap.get(packageName)) != null) {
            result = info.shouldBlockStartProcess;
            if (result) {
                if (LOGDEBUG) {
                    VSlog.d(CRASH_TAG, "blocking package " + packageName + " startup.");
                }
            } else if (info.processRecord != null && info.processRecord.processName.equals(processName)) {
                info.processNewStartTime = SystemClock.elapsedRealtime();
                if (info.appCrashCount > 0 && !info.alreadyReported) {
                    if (this.mAppErrorHandler.hasMessages(101, info)) {
                        this.mAppErrorHandler.removeMessages(101, info);
                    }
                    Message checkRescueResult = this.mAppErrorHandler.obtainMessage(101, info);
                    checkRescueResult.setCallback(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$shouldBlockProcessStartUp$4(info);
                        }
                    });
                    this.mAppErrorHandler.sendMessageDelayed(checkRescueResult, ActivityManagerConstants.MIN_CRASH_INTERVAL + 500);
                }
            }
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldBlockProcessStartUp$4(CrashAppInfo info) {
        checkRescueResult(info, true);
    }

    private void checkRescueResult(CrashAppInfo infoToCheck, boolean processStarted) {
        if (infoToCheck != null) {
            if (processStarted && SystemClock.elapsedRealtime() - infoToCheck.processNewStartTime >= ActivityManagerConstants.MIN_CRASH_INTERVAL && hasBeenRescued(infoToCheck)) {
                VSlog.d(CRASH_TAG, infoToCheck.packageName + " alive for more than crash interval, rescue might succeed");
                infoToCheck.exeResult |= Integer.MIN_VALUE;
                infoToCheck.report();
            } else if (SystemClock.elapsedRealtime() - infoToCheck.appcrashTimeMills < ActivityManagerConstants.MIN_CRASH_INTERVAL) {
                if (LOGDEBUG) {
                    VSlog.d(CRASH_TAG, "rescue failed for " + infoToCheck.packageName);
                }
                infoToCheck.exeResult &= Integer.MAX_VALUE;
                infoToCheck.report();
            }
        }
    }

    private boolean hasBeenRescued(CrashAppInfo infoToCheck) {
        if (infoToCheck.appCrashCount == 1 && infoToCheck.currentRescueStatus == 16) {
            return true;
        }
        return infoToCheck.appCrashCount > 1 && infoToCheck.currentRescueStatus > 0 && (infoToCheck.exeResult & 14) != 0;
    }

    private void updateCrashAppInfo(ProcessRecord app) {
        String pkgName = app.info.packageName;
        CrashAppInfo currentCrashAppInfo = crashAppInfoMap.get(pkgName);
        currentCrashAppInfo.processRecord = app;
        currentCrashAppInfo.isSystemApp = isSystemAppInstall(app);
        currentCrashAppInfo.isPersistentProcess = app.isPersistent();
        currentCrashAppInfo.hasNoActivityComponent = sIsDebugMode || notContainActivityComponent(app);
        currentCrashAppInfo.averageAliveDuration = (((currentCrashAppInfo.averageAliveDuration * currentCrashAppInfo.appCrashCount) + SystemClock.uptimeMillis()) - app.getStartUptime()) / (currentCrashAppInfo.appCrashCount + 1);
        crashAppInfoMap.put(pkgName, currentCrashAppInfo);
    }

    private boolean allowRescueCurCrashType(String exType, String exMsg, String exStackTrace, CrashAppInfo info) {
        boolean result = false;
        if ("Native crash".equals(exType)) {
            if (sDexFileDamageErrorTypeList != null && exStackTrace != null && allowRescueCurNEKeyword(exStackTrace)) {
                Iterator<String> it = sDexFileDamageErrorTypeList.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    String sigType = it.next();
                    if (exStackTrace.contains(sigType)) {
                        result = true;
                        break;
                    }
                }
            }
            if (!result) {
                result = info.appCrashCount > 5 && info.isSystemApp;
                info.additionalRescueForNE = true;
            }
        }
        if (sRescueJETypeList != null && sRescueJETypeList.contains(exType)) {
            return true;
        }
        return result;
    }

    private boolean allowRescueCurNEKeyword(String exStackTrace) {
        boolean result = false;
        if (sRescueNEKeywordList != null) {
            if (sRescueNEKeywordList.contains(ALLOW_ALL_NEKEYWORD_IDENTIFICATION)) {
                result = true;
            }
            for (String keyword : sRescueNEKeywordList) {
                if (exStackTrace.contains(keyword)) {
                    result = true;
                }
            }
        }
        return result;
    }

    public PackageManagerInternal getPackageManagerInternalLocked() {
        if (this.mPackageManagerInt == null) {
            this.mPackageManagerInt = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
        }
        return this.mPackageManagerInt;
    }

    private void rescanAbiCheck(CrashAppInfo appinfo, ProcessRecord app) {
        if (isNeedRescan(app)) {
            VSlog.w(CRASH_TAG, "rescanAbi for: " + appinfo.packageName);
            rescanAbi(appinfo, app);
        }
    }

    private void rescanAbi(CrashAppInfo appinfo, ProcessRecord app) {
        String sourceDir = app.info.sourceDir;
        String apkPath = sourceDir.substring(0, sourceDir.lastIndexOf("/"));
        if (apkPath == null) {
            return;
        }
        File installPkgFile = new File(apkPath);
        if (!installPkgFile.exists()) {
            return;
        }
        AndroidPackage newPkg = getPackageManagerInternalLocked().scanPackageAbi(installPkgFile, app.info, 0L, UserHandle.SYSTEM);
        if (newPkg != null) {
            VSlog.i(CRASH_TAG, "rescanAbi successful!");
            appinfo.exeResult |= 65536;
        } else {
            VSlog.e(CRASH_TAG, "rescanAbi failed.");
            appinfo.exeResult |= 131072;
        }
        scheduleCheckRescueResultOrFailed(appinfo, -1);
    }

    private class AppCrashBroadcastReceiver extends BroadcastReceiver {
        private AppCrashBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VSlog.i(AppCrashRescueUtil.CRASH_TAG, "onReceive action is " + action);
            if ("android.vivo.bbklog.action.CHANGED".equals(action)) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                AppCrashRescueUtil.LOGDEBUG = status;
                VSlog.i(AppCrashRescueUtil.CRASH_TAG, "BBKLOG status: " + AppCrashRescueUtil.LOGDEBUG);
            } else if ("android.intent.action.DOWNLOAD_COMPLETE".equals(action)) {
                final long id = intent.getLongExtra("extra_download_id", -1L);
                VSlog.i(AppCrashRescueUtil.CRASH_TAG, "Received download id: " + id);
                AppCrashRescueUtil.this.mAppErrorHandler.post(new Runnable() { // from class: com.android.server.am.AppCrashRescueUtil.AppCrashBroadcastReceiver.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AppCrashRescueUtil.this.downloadApkStatusCheck(id, true);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void downloadApkStatusCheck(long downloadId, boolean needInstall) {
        ArrayList<CrashAppInfo> valuesList = new ArrayList<>(crashAppInfoMap.values());
        if (sUndeletedFileDownloadid.contains(Long.valueOf(downloadId)) && this.mDownloadManager != null) {
            this.mDownloadManager.remove(downloadId);
            VSlog.i(CRASH_TAG, "download id: " + downloadId + " was added before reboot, remove it now.");
            return;
        }
        Iterator<CrashAppInfo> it = valuesList.iterator();
        while (it.hasNext()) {
            CrashAppInfo appinfo = it.next();
            if (downloadId == appinfo.downloadId) {
                Cursor cursor = this.mDownloadManager.query(new DownloadManager.Query().setFilterById(downloadId));
                try {
                    try {
                        if (cursor.moveToFirst()) {
                            int status = cursor.getInt(cursor.getColumnIndex(MTKMFRCController.CALLBACK_TAG_STATUS));
                            VSlog.i(CRASH_TAG, "download apk " + appinfo.packageName + " status: " + status);
                            switch (status) {
                                case 2:
                                    VSlog.i(CRASH_TAG, "downloding " + appinfo.packageName + " ...");
                                    break;
                                case 4:
                                    VSlog.i(CRASH_TAG, "downloding " + appinfo.packageName + " pause.");
                                    break;
                                case 8:
                                    appinfo.currentRescueStatus = 6;
                                    appinfo.exeResult |= 64;
                                    if (needInstall) {
                                        installPkgByStore(appinfo, true, null);
                                        break;
                                    }
                                    break;
                                case 16:
                                    VSlog.w(CRASH_TAG, "downloding " + appinfo.packageName + " failed!");
                                    appinfo.currentRescueStatus = 7;
                                    appinfo.exeResult |= 128;
                                    break;
                            }
                        } else {
                            VSlog.e(CRASH_TAG, "No status found for appcrash download!");
                        }
                    } catch (Exception e) {
                        VSlog.e(CRASH_TAG, "catch ex in downloadApkStatusCheck", e.fillInStackTrace());
                        if (cursor != null) {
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
    }

    private void registerAppCrashReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.vivo.bbklog.action.CHANGED");
        filter.addAction("android.intent.action.DOWNLOAD_COMPLETE");
        this.mAppCrashBroadcastReceiver = new AppCrashBroadcastReceiver();
        this.mContext.registerReceiver(this.mAppCrashBroadcastReceiver, filter, null, this.mAppErrorHandler, 2);
    }
}
