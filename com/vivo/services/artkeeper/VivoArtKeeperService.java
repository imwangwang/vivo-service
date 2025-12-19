package com.vivo.services.artkeeper;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.dex.DexMetadataHelper;
import android.content.pm.parsing.result.ParseResult;
import android.content.pm.parsing.result.ParseTypeImpl;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.NtpTrustedTime;
import com.android.server.ServiceThread;
import com.android.server.pm.pkg.AndroidPackage;
import com.vivo.dmgen.Dmgen;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.channels.FileLock;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import libcore.util.HexEncoding;
import vendor.vivoservices.x.com.google.common.net.HttpHeaders;
import vivo.app.artkeeper.IVivoArtKeeperManager;
import vivo.app.artkeeper.IVivoDexoptStatusCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoArtKeeperService extends IVivoArtKeeperManager.Stub {
    private static final String APK_FILE_EXTENSION = ".apk";
    static final int ARTAPP_DISABLE = -1;
    static final int ARTAPP_ENABLE = 1;
    static final int ARTAPP_UNKNOW = 0;
    static final int CONNECT_TIMEOUT = 1000;
    static final int DATA_CONNECT = 2;
    private static final boolean DBG = false;
    static final int DEFAULT_TASK_TIME_OUT = 5;
    static final int DEFULAT_READ_DATABASE_TIMEOUT = 1;
    private static final String DEX_METADATA_FILE_EXTENSION = ".dm";
    private static final String DOMAIN_KEY = "artkeeper_profile_domain_key";
    static final int DOWNLOAD_BUFFER_SIZE = 4096;
    private static final String HOST_OVERSEAS_DEFAULT = "NOTHING";
    private static final String InitialDatetimeStorePath = "/data/vivo-common/backup/initial_date_time";
    private static final String KEY_ARTPP_ENABLED = "artpp_enabled";
    static final int MAX = 8096;
    private static final int MAX_THREAD_COUNT = 4;
    static final int NET_DISCONNECT = 0;
    private static final int OnDemandDexoptPropVersion;
    private static final int OnDemandDexoptVersion = 1;
    private static final String PKG_NAME = "com.vivo.services.artkeeper";
    static final int PROF_MAX_SIZE = 2097152;
    private static final String PropInitialSystemTimeMillis = "persist.vivo.initial_system_time_millis";
    static final int READ_TIMEOUT = 3000;
    public static boolean SERIES_OVERSEAS = false;
    private static final boolean SupportOnDemandDexopt;
    private static final String TAG = "VivoArtKeeperService";
    private static final String USABLE_DEX_METADATA_DIR = "/data/misc/dexmetadata";
    private static final String VDEX_DOMAIN_KEY = "cloudvdex_vdex_domain_key";
    static final int VDEX_MAX_SIZE = 5242880;
    static final int WIFI_CONNECT = 1;
    static final String artAppEnable = "artpp_enabled";
    private static final Boolean cloudVerifySupport;
    static final String defaultCloudVdexUrl;
    private static String defaultCloudVdexUrlOverseas = null;
    private static String defaultUrlOverseas = null;
    static final String localAbsCloudVdexDir = "/data/misc/dexmetadata/";
    static final String localAbsProfileDir = "/data/misc/usable-profiles/";
    private static int mArtAppStatus = 0;
    private static ExecutorService mThreadPool = null;
    private static VivoArtKeeperService sInstance = null;
    static final String vdexProject = "ro.build.cloudvdex.project";
    static final String vdexSdkVersion = "ro.build.cloudvdex.sdk_version";
    static final String vdexVersion = "ro.build.cloudvdex.vdex_version";
    private ConnectivityManager mCm;
    private Context mContext;
    private Dmgen mDmgen;
    private final ArtKeeperHandler mHandler;
    private final ServiceThread mHandlerThread;
    private NtpTrustedTime mInitialTime;
    private OnDemandDexoptJob mOnDemandDexoptJob;
    private PackageManager mPackageManager;
    static final boolean cloudvdexTest = SystemProperties.getBoolean("persist.vivo.cloudvdex.test", false);
    static final Boolean artAppSupport = Boolean.valueOf(SystemProperties.getBoolean("ro.build.artpp.support", false));
    static final String profileVersion = "ro.build.artpp.profile_version";
    static final String defaultUrl = "https://artpp-vivofs.vivo.com.cn/artpp/profiles/" + SystemProperties.get(profileVersion, "010") + "/";
    static final Boolean cloudVdexSupport = Boolean.valueOf(SystemProperties.getBoolean("ro.build.cloudvdex.support", false));
    private Handler mUiHandler = new Handler(Looper.getMainLooper()) { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.1
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
        }
    };
    private ConnectivityManager.NetworkCallback mNetworkCallback = new ConnectivityManager.NetworkCallback() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.2
        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) throws IOException {
            VivoArtKeeperService.this.recordInitialSystemTimeMillis();
        }
    };

    static {
        defaultCloudVdexUrl = (cloudvdexTest ? "https://cvstatic-test.vivo.com.cn/cloudverify/dexmetadata/" : "https://cvstatic.vivo.com.cn/cloudverify/dexmetadata/") + SystemProperties.get(vdexSdkVersion, "31") + "/" + SystemProperties.get(vdexVersion, "027") + "/" + SystemProperties.get(vdexProject, "common") + "/";
        mThreadPool = Executors.newFixedThreadPool(4);
        mArtAppStatus = -1;
        SERIES_OVERSEAS = SystemProperties.getBoolean(ISystemPropKey.VERSION_OVERSEA, false);
        cloudVerifySupport = Boolean.valueOf(SystemProperties.getBoolean("ro.build.cloudvdex.support", false));
        OnDemandDexoptPropVersion = SystemProperties.getInt("persist.vivo.on_demand_dexopt.version", 0);
        SupportOnDemandDexopt = SystemProperties.getBoolean("persist.vivo.on_demand_dexopt.support", false);
    }

    private VivoArtKeeperService(Context context) {
        this.mPackageManager = null;
        VSlog.d(TAG, "artKeeper Service start");
        this.mContext = context;
        this.mPackageManager = context.getPackageManager();
        this.mHandlerThread = new ServiceThread(TAG, 10, true);
        this.mHandlerThread.start();
        this.mHandler = new ArtKeeperHandler(this.mHandlerThread.getLooper());
        ArtKeeperObserver artkeeperObserver = new ArtKeeperObserver(this.mHandler);
        artkeeperObserver.observe();
        if (SERIES_OVERSEAS && this.mContext != null) {
            int artppValue = Settings.Global.getInt(this.mContext.getContentResolver(), "artpp_enabled", -100);
            if (artppValue == -100) {
                Settings.Global.putInt(this.mContext.getContentResolver(), "artpp_enabled", 1);
            }
        }
    }

    public static synchronized VivoArtKeeperService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoArtKeeperService(context);
        }
        return sInstance;
    }

    public void systemReady(final boolean isDeviceUpgrading, final boolean isFirstBoot) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws IOException {
                this.f$0.lambda$systemReady$0(isDeviceUpgrading, isFirstBoot);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$systemReady$0(boolean isDeviceUpgrading, boolean isFirstBoot) throws IOException {
        VSlog.d(TAG, "VivoArtKeeperService systemReady");
        this.mCm = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        if (!tryGetInitialSystemClockMillis()) {
            if (isDeviceUpgrading) {
                String projectName = SystemProperties.get("ro.vivo.product.model", "");
                if ("".equals(projectName)) {
                    recordInitialSystemTimeToPropAndBackup(0L);
                    return;
                } else {
                    long projectOnTheMarketTime = VivoProjectsOnTheMarketTime.getProjectOnTheMarketTime(projectName);
                    recordInitialSystemTimeToPropAndBackup(projectOnTheMarketTime);
                    return;
                }
            }
            if (isFirstBoot) {
                if (this.mCm != null) {
                    this.mCm.registerDefaultNetworkCallback(this.mNetworkCallback, this.mHandler);
                }
            } else if (this.mCm != null) {
                this.mCm.registerDefaultNetworkCallback(this.mNetworkCallback, this.mHandler);
            }
        }
    }

    private static boolean tryGetInitialSystemClockMillis() {
        String initialSystemTimeMillisPropVal = SystemProperties.get(PropInitialSystemTimeMillis, "");
        if (!"".equals(initialSystemTimeMillisPropVal)) {
            return true;
        }
        File file = new File(InitialDatetimeStorePath);
        if (!file.exists()) {
            return false;
        }
        try {
            FileReader reader = new FileReader(file);
            try {
                BufferedReader br = new BufferedReader(reader);
                String timeStr = br.readLine();
                if (timeStr != null) {
                    Long.valueOf(timeStr).longValue();
                    SystemProperties.set(PropInitialSystemTimeMillis, timeStr);
                    reader.close();
                    return true;
                }
                reader.close();
                return false;
            } finally {
            }
        } catch (Exception e) {
            VSlog.e(TAG, "tryGetInitialSystemClockMillis: " + e);
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recordInitialSystemTimeMillis() throws IOException {
        NtpTrustedTime.TimeResult ntpResult;
        this.mInitialTime = NtpTrustedTime.getInstance(this.mContext);
        boolean refreshSuccess = this.mInitialTime.forceRefresh();
        VSlog.d(TAG, "initial time refresh: " + refreshSuccess);
        if (refreshSuccess && (ntpResult = this.mInitialTime.getCachedTimeResult()) != null) {
            boolean writeSuccess = recordInitialSystemTimeToPropAndBackup(ntpResult.getTimeMillis());
            VSlog.d(TAG, "writeInitialDatetimeToBackup: " + writeSuccess);
            if (this.mCm != null) {
                this.mCm.unregisterNetworkCallback(this.mNetworkCallback);
            }
        }
    }

    private boolean recordInitialSystemTimeToPropAndBackup(long initialSystemTimeMillis) throws IOException {
        VSlog.d(TAG, "writeInitialDatetimeToBackup: " + initialSystemTimeMillis);
        String initialSystemTimeMillisStr = Long.toString(initialSystemTimeMillis);
        SystemProperties.set(PropInitialSystemTimeMillis, initialSystemTimeMillisStr);
        try {
            FileOutputStream fos = new FileOutputStream(InitialDatetimeStorePath);
            try {
                fos.write(initialSystemTimeMillisStr.getBytes(), 0, initialSystemTimeMillisStr.getBytes().length);
                fos.close();
                return true;
            } finally {
            }
        } catch (Exception e) {
            VSlog.d(TAG, "writeInitialDatetimeToBackup: " + e);
            return false;
        }
    }

    private boolean checkIsSystemApp(String packageName) throws PackageManager.NameNotFoundException {
        try {
            ApplicationInfo info = this.mPackageManager.getApplicationInfo(packageName, 0);
            return (info.flags & 1) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "Failed get application info for uid: " + packageName + ", " + e);
            return false;
        }
    }

    public boolean prepareUsableProfileMethodTask(String packageName, String md5, boolean forceDownload, int timeOut, boolean block) {
        if (!artAppSupport.booleanValue()) {
            VSlog.d(TAG, "artApp isn't support");
            return false;
        }
        return prepareUsableProfileMethodTaskLI(packageName, md5, forceDownload, timeOut, block);
    }

    public boolean isArtppSupported() {
        return artAppSupport.booleanValue() && (checkIsSystemApp("com.bbk.appstore") || checkIsSystemApp("com.vivo.appstore"));
    }

    private int downloadFile(HttpURLConnection connection, FileOutputStream outputStream) throws IOException {
        if (connection == null || outputStream == null) {
            return -1;
        }
        InputStream inputStream = null;
        int totalBytesRead = 0;
        byte[] buffer = new byte[4096];
        try {
            try {
                inputStream = connection.getInputStream();
                while (true) {
                    int bytesRead = inputStream.read(buffer);
                    if (bytesRead == -1) {
                        break;
                    }
                    totalBytesRead += bytesRead;
                    outputStream.write(buffer, 0, bytesRead);
                }
                outputStream.flush();
                VSlog.d(TAG, "finish downloadFile");
                return totalBytesRead;
            } finally {
                try {
                    inputStream.close();
                } catch (Exception ex) {
                    VSlog.e(TAG, "downloadFile close failed:" + ex);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Downloaded failed:" + e);
            try {
                inputStream.close();
            } catch (Exception ex2) {
                VSlog.e(TAG, "downloadFile close failed:" + ex2);
            }
            return -1;
        }
    }

    boolean prepareWithDownload(URL url, FileOutputStream output, long maxFileSize) {
        if (url == null || output == null) {
            return false;
        }
        HttpURLConnection connection = null;
        try {
            try {
                if (getConnectStatus() == 0) {
                    if (0 != 0) {
                        connection.disconnect();
                    }
                    return false;
                }
                HttpURLConnection connection2 = (HttpURLConnection) url.openConnection();
                connection2.setConnectTimeout(1000);
                connection2.setReadTimeout(3000);
                connection2.setRequestProperty(HttpHeaders.ACCEPT_ENCODING, "identity");
                connection2.setRequestMethod("GET");
                connection2.connect();
                if (connection2.getResponseCode() != 200) {
                    VSlog.e(TAG, "Server returned HTTP " + connection2.getResponseCode() + " " + connection2.getResponseMessage());
                    if (connection2 != null) {
                        connection2.disconnect();
                    }
                    return false;
                }
                long fileSize = connection2.getContentLength();
                if (fileSize > 0 && fileSize <= maxFileSize) {
                    long bytesRead = downloadFile(connection2, output);
                    VSlog.d(TAG, "bytesRead = " + bytesRead);
                    if (bytesRead != fileSize) {
                        VSlog.e(TAG, "Failed to download file fileSize=" + fileSize);
                        if (connection2 != null) {
                            connection2.disconnect();
                        }
                        return false;
                    }
                    if (connection2 == null) {
                        return true;
                    }
                    connection2.disconnect();
                    return true;
                }
                VSlog.e(TAG, "illegal file fileSize=" + fileSize);
                if (connection2 != null) {
                    connection2.disconnect();
                }
                return false;
            } catch (Exception e) {
                VSlog.e(TAG, "prepareWithDownload exception:" + e);
                if (0 != 0) {
                    connection.disconnect();
                }
                return false;
            }
        } catch (Throwable th) {
            if (0 != 0) {
                connection.disconnect();
            }
            throw th;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:136:0x0375  */
    /* JADX WARN: Removed duplicated region for block: B:149:0x03bc A[Catch: Exception -> 0x03d2, TryCatch #24 {Exception -> 0x03d2, blocks: (B:147:0x03b6, B:149:0x03bc, B:151:0x03c2, B:152:0x03c9), top: B:242:0x03b6 }] */
    /* JADX WARN: Removed duplicated region for block: B:152:0x03c9 A[Catch: Exception -> 0x03d2, TRY_LEAVE, TryCatch #24 {Exception -> 0x03d2, blocks: (B:147:0x03b6, B:149:0x03bc, B:151:0x03c2, B:152:0x03c9), top: B:242:0x03b6 }] */
    /* JADX WARN: Removed duplicated region for block: B:180:0x0447  */
    /* JADX WARN: Removed duplicated region for block: B:197:0x048e  */
    /* JADX WARN: Removed duplicated region for block: B:209:0x04cc  */
    /* JADX WARN: Removed duplicated region for block: B:212:0x03e9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:222:0x0399 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:35:0x0196 A[Catch: all -> 0x0412, Exception -> 0x0417, TRY_LEAVE, TryCatch #32 {Exception -> 0x0417, all -> 0x0412, blocks: (B:33:0x0185, B:35:0x0196, B:50:0x01de), top: B:263:0x0185 }] */
    /* JADX WARN: Removed duplicated region for block: B:49:0x01dd  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    boolean prepareUsableProfileMethod(java.lang.String r27, java.lang.String r28, boolean r29) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1229
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.artkeeper.VivoArtKeeperService.prepareUsableProfileMethod(java.lang.String, java.lang.String, boolean):boolean");
    }

    /* JADX WARN: Removed duplicated region for block: B:140:0x0364 A[Catch: Exception -> 0x0371, TryCatch #8 {Exception -> 0x0371, blocks: (B:138:0x035e, B:140:0x0364, B:142:0x036a), top: B:206:0x035e }] */
    /* JADX WARN: Removed duplicated region for block: B:183:0x041f  */
    /* JADX WARN: Removed duplicated region for block: B:195:0x045d  */
    /* JADX WARN: Removed duplicated region for block: B:226:0x0388 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:240:0x0341 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    boolean prepareUsableVdexMethod(java.lang.String r26, java.lang.String r27, boolean r28) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1118
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.artkeeper.VivoArtKeeperService.prepareUsableVdexMethod(java.lang.String, java.lang.String, boolean):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateArtAppEnable() {
        try {
            synchronized (this) {
                mArtAppStatus = Settings.Global.getInt(this.mContext.getContentResolver(), "artpp_enabled", -1);
                VSlog.d(TAG, "updateArtAppEnable = " + mArtAppStatus);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Failed get artAppStatus:" + e);
        }
    }

    boolean confirmArtKeeperStatus() {
        synchronized (this) {
            if (mArtAppStatus == 1) {
                VSlog.d(TAG, "artApp is enabled");
                return true;
            }
            if (mArtAppStatus == -1) {
                VSlog.d(TAG, "artApp is disable and not ask");
                return false;
            }
            final VivoArtKeeperWarnDialog vivoArtKeeperWarnDialog = VivoArtKeeperWarnDialog.getInstance(this.mContext, this.mUiHandler);
            this.mUiHandler.post(new Runnable() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.3
                @Override // java.lang.Runnable
                public void run() {
                    vivoArtKeeperWarnDialog.ShowArtKeeperWarnDialog();
                }
            });
            return false;
        }
    }

    int getConnectStatus() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            NetworkInfo currentConnection = connectivityManager.getActiveNetworkInfo();
            boolean isConnected = currentConnection != null && currentConnection.isConnected();
            if (!isConnected) {
                VSlog.d(TAG, "net isn't connect");
                return 0;
            }
            if (currentConnection.getType() == 1) {
                VSlog.d(TAG, "is wifi connect");
                return 1;
            }
            VSlog.d(TAG, "wifi isn't connect");
            return 2;
        } catch (Exception e) {
            VSlog.e(TAG, "getConnectStatus: " + e);
            return 0;
        }
    }

    boolean checkIfAllow(int uid) {
        if (uid == 1000) {
            return true;
        }
        try {
            String packageName = this.mPackageManager.getNameForUid(uid);
            if (packageName != null) {
                VSlog.d(TAG, "check packageName = " + packageName);
            }
            if (packageName == null) {
                return false;
            }
            if (!packageName.equals("com.bbk.appstore") && !packageName.equals("com.android.packageinstaller") && !packageName.equals("com.vivo.appstore")) {
                return false;
            }
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "Failed get name for uid:" + uid + " " + e);
            return false;
        }
    }

    boolean prepareUsableProfileMethodTaskLI(final String packageName, final String md5, final boolean forceDownload, int timeOut, boolean block) {
        VSlog.d(TAG, "packageName=" + packageName + " md5=" + md5 + " forceDownload=" + forceDownload + " timeOut=" + timeOut + " block=" + block);
        if (!forceDownload) {
            VSlog.d(TAG, "forceDownload is false");
            return false;
        }
        if (!checkIfAllow(Binder.getCallingUid())) {
            VSlog.d(TAG, "check uid is denied");
            return false;
        }
        if (!confirmArtKeeperStatus()) {
            VSlog.d(TAG, "skip profile download");
            return false;
        }
        if (timeOut < 0 || timeOut > 10) {
            timeOut = 5;
        }
        VSlog.d(TAG, "prepareUsableProfileMethod start taks");
        FutureTask<Boolean> task = new FutureTask<>(new Callable<Boolean>() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.4
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // java.util.concurrent.Callable
            public Boolean call() {
                return Boolean.valueOf(VivoArtKeeperService.this.prepareUsableProfileMethod(packageName, md5, forceDownload));
            }
        });
        mThreadPool.submit(task);
        if (!block) {
            return true;
        }
        try {
            boolean result = task.get(timeOut, TimeUnit.SECONDS).booleanValue();
            return result;
        } catch (InterruptedException e) {
            VSlog.e(TAG, "InterruptedException :" + e);
            return false;
        } catch (CancellationException e2) {
            VSlog.e(TAG, "CancellationException :" + e2);
            return false;
        } catch (ExecutionException e3) {
            VSlog.e(TAG, "ExecutionException :" + e3);
            return false;
        } catch (TimeoutException e4) {
            task.cancel(true);
            VSlog.e(TAG, "TimeoutException :" + e4);
            return false;
        }
    }

    class ArtKeeperHandler extends Handler {
        ArtKeeperHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
        }
    }

    private final class ArtKeeperObserver extends ContentObserver {
        public ArtKeeperObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoArtKeeperService.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Global.getUriFor("artpp_enabled"), false, this, -1);
            VivoArtKeeperService.this.updateArtAppEnable();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoArtKeeperService.this.updateArtAppEnable();
        }
    }

    public static boolean prepareAppArtppProfiles(AndroidPackage pkg) {
        String usableProfAbsPath = localAbsProfileDir + pkg.getPackageName() + ".prof";
        File profileFile = new File(getPrebuildProfilePath(pkg));
        File usableProfileFile = new File(usableProfAbsPath);
        if (!profileFile.exists() && usableProfileFile.exists() && copyFile(usableProfileFile, profileFile)) {
            return true;
        }
        return false;
    }

    private static String getPrebuildProfilePath(AndroidPackage pkg) {
        return pkg.getBaseApkPath() + ".prof";
    }

    public static boolean prepareAppArtppDexMetadata(AndroidPackage pkg) {
        File usableDexMetadataFile;
        String codePath = pkg.getBaseApkPath();
        String dexMetadataPath = codePath.substring(0, codePath.length() - ".apk".length()) + ".dm";
        File dexMetadataFile = new File(dexMetadataPath);
        if (!cloudVerifySupport.booleanValue() || dexMetadataFile.exists() || (usableDexMetadataFile = findUsableDexMetadataForFile(pkg)) == null || !copyFile(usableDexMetadataFile, dexMetadataFile)) {
            return false;
        }
        if (usableDexMetadataFile.exists()) {
            usableDexMetadataFile.delete();
        }
        String packageName = pkg.getPackageName();
        long versionCode = pkg.getLongVersionCode();
        ParseTypeImpl input = ParseTypeImpl.forDefaultParsing();
        ParseResult result = DexMetadataHelper.validateDexMetadataFile(input.reset(), dexMetadataPath, packageName, versionCode, true);
        if (result.isError()) {
            VSlog.w(TAG, "Failed parse during prepare artpp dexmetadata: " + result.getErrorMessage());
            if (dexMetadataFile.exists()) {
                dexMetadataFile.delete();
            }
            return false;
        }
        return true;
    }

    public static boolean pkgInInstallDexoptWhiteList(String packageName) {
        return VivoInstallDexoptWhiteList.pkgInInstallDexoptWhiteList(packageName);
    }

    private static boolean copyFile(File src, File dst) throws IOException {
        try {
            FileInputStream is = new FileInputStream(src);
            try {
                FileOutputStream os = new FileOutputStream(dst);
                try {
                    byte[] buffer = new byte[1024];
                    while (true) {
                        int length = is.read(buffer);
                        if (length > 0) {
                            os.write(buffer, 0, length);
                        } else {
                            os.close();
                            is.close();
                            return true;
                        }
                    }
                } finally {
                }
            } finally {
            }
        } catch (IOException e) {
            if (dst.exists()) {
                dst.delete();
            }
            return false;
        }
    }

    public static File findUsableDexMetadataForFile(AndroidPackage pkg) throws IOException {
        if (!cloudVerifySupport.booleanValue()) {
            return null;
        }
        File targetFile = new File(pkg.getBaseApkPath());
        if (!targetFile.exists()) {
            return null;
        }
        String usableDexMetadataGlob = "glob:/data/misc/dexmetadata/" + pkg.getPackageName() + "-*.dm";
        final PathMatcher pathMatcher = FileSystems.getDefault().getPathMatcher(usableDexMetadataGlob);
        final Path[] matchUsableDmPath = {null};
        try {
            Files.walkFileTree(Paths.get(USABLE_DEX_METADATA_DIR, new String[0]), new SimpleFileVisitor<Path>() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.5
                @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                public FileVisitResult visitFile(Path path, BasicFileAttributes basicFileAttributes) throws IOException {
                    if (pathMatcher.matches(path) && Files.size(path) > 0) {
                        matchUsableDmPath[0] = path;
                        return FileVisitResult.TERMINATE;
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            if (matchUsableDmPath[0] == null) {
                VSlog.v(TAG, "Failed to find usable dex metadata: no such files");
                return null;
            }
            return matchUsableDmPath[0].toFile();
        } catch (IOException e) {
            VSlog.v(TAG, "Failed to findUsableDexMetadataForFile: " + e);
            return null;
        }
    }

    private static File getUsableDexMetadataFile(String packageName, String hash) throws IOException {
        String dmName = packageName + "-" + hash + ".dm";
        String tmpDmName = packageName + "-" + hash + "-tmp.dm";
        String dmPath = Paths.get(USABLE_DEX_METADATA_DIR, dmName).toAbsolutePath().toString();
        String tmpDmPath = Paths.get(USABLE_DEX_METADATA_DIR, tmpDmName).toAbsolutePath().toString();
        FileLock fileLock = null;
        try {
            try {
                FileOutputStream fos = new FileOutputStream(tmpDmPath);
                try {
                    fileLock = fos.getChannel().tryLock();
                    File usableDexMetadataFile = fileLock != null ? new File(dmPath) : null;
                    fos.close();
                    return usableDexMetadataFile;
                } catch (Throwable th) {
                    try {
                        fos.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "failed to get usable dm file" + e);
                if (fileLock == null) {
                    return null;
                }
                try {
                    fileLock.release();
                    return null;
                } catch (Exception e2) {
                    return null;
                }
            }
        } finally {
            if (fileLock != null) {
                try {
                    fileLock.release();
                } catch (Exception e3) {
                }
            }
        }
    }

    private static String computeDigest(File file, MessageDigest md) throws IOException {
        int numRead;
        if (md == null) {
            return null;
        }
        InputStream is = new FileInputStream(file);
        try {
            DigestInputStream dis = new DigestInputStream(is, md);
            try {
                byte[] buffer = new byte[1024];
                do {
                    numRead = dis.read(buffer);
                } while (numRead != -1);
                dis.close();
                is.close();
                String digest = HexEncoding.encodeToString(md.digest(), false);
                return digest;
            } finally {
            }
        } catch (Throwable th) {
            try {
                is.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    public static boolean removeUsableDexMetadata(String packageName) throws IOException {
        File tmpFile;
        if (!cloudVerifySupport.booleanValue() || packageName == null || packageName.isEmpty()) {
            return false;
        }
        String usableDexMetadataGlob = "glob:/data/misc/dexmetadata/" + packageName + "-*.dm";
        final PathMatcher pathMatcher = FileSystems.getDefault().getPathMatcher(usableDexMetadataGlob);
        final ArrayList<Path> usableDexMetadataPaths = new ArrayList<>();
        try {
            Files.walkFileTree(Paths.get(USABLE_DEX_METADATA_DIR, new String[0]), new SimpleFileVisitor<Path>() { // from class: com.vivo.services.artkeeper.VivoArtKeeperService.6
                @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                public FileVisitResult visitFile(Path path, BasicFileAttributes basicFileAttributes) throws IOException {
                    if (pathMatcher.matches(path)) {
                        usableDexMetadataPaths.add(path);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            boolean result = true;
            Iterator<Path> it = usableDexMetadataPaths.iterator();
            while (it.hasNext()) {
                Path usableDexMetadataPath = it.next();
                if (usableDexMetadataPath != null && (tmpFile = usableDexMetadataPath.toFile()) != null && tmpFile.exists() && !tmpFile.delete()) {
                    result = false;
                    VSlog.d(TAG, "Failed to remove usable dex metadata: " + usableDexMetadataPath);
                }
            }
            return result;
        } catch (IOException e) {
            return false;
        }
    }

    public int createDexMetadata(String packageName) {
        return getDmgenService().createDexMetadata(packageName);
    }

    public int removeDexMetadata(String packageName) {
        return getDmgenService().removeDexMetadata(packageName);
    }

    public boolean isSupportedSdkVersion(int sdkVersion) {
        getDmgenService();
        return Dmgen.isSupportedSdkVersion(sdkVersion);
    }

    private synchronized Dmgen getDmgenService() {
        if (this.mDmgen == null) {
            this.mDmgen = new Dmgen(this.mContext);
        }
        return this.mDmgen;
    }

    public boolean cancelDexoptJob() {
        if (SupportOnDemandDexopt) {
            return getOnDemandDexoptJob().cancel();
        }
        return false;
    }

    public List<String> getDexoptPackages() {
        if (SupportOnDemandDexopt) {
            return getOnDemandDexoptJob().getDexoptPackages();
        }
        return null;
    }

    public boolean startDexoptJob(IVivoDexoptStatusCallback callback) {
        if (!SupportOnDemandDexopt) {
            return false;
        }
        if (1 != OnDemandDexoptPropVersion) {
            VSlog.e(TAG, "start onDemand dexopt job version not match, current version: 1, prop version:" + OnDemandDexoptPropVersion);
            return false;
        }
        return getOnDemandDexoptJob().start(callback);
    }

    public boolean notifyDexoptForegroundStatus(boolean foreground) {
        if (SupportOnDemandDexopt) {
            return getOnDemandDexoptJob().notifyDexoptForegroundStatus(foreground);
        }
        return false;
    }

    public int getDexoptEstimatedTimeInMinutes() {
        if (SupportOnDemandDexopt) {
            return getOnDemandDexoptJob().getDexoptEstimatedTimeInMinutes();
        }
        return -1;
    }

    private synchronized OnDemandDexoptJob getOnDemandDexoptJob() {
        if (this.mOnDemandDexoptJob == null) {
            this.mOnDemandDexoptJob = new OnDemandDexoptJob(this.mContext);
        }
        return this.mOnDemandDexoptJob;
    }
}
