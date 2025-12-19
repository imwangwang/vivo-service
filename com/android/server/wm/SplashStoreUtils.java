package com.android.server.wm;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.Environment;
import android.os.FileUtils;
import android.os.Handler;
import android.os.UserHandle;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.policy.IVivoRatioControllerUtils;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SplashStoreUtils {
    private static final String BITMAP_EXTENSION = ".jpg";
    private static final String BLACKLIST_STRING = "blacklist";
    private static final String DATA_EXTENSION = ".data";
    private static final String DEF_STRING = "_def";
    private static final String EXPAND_STRING = "_expand";
    private static final String FOLDED_STRING = "_folded";
    private static final String LANDSCAPE_270_STRING = "_landscape270";
    private static final String LANDSCAPE_90_STRING = "_landscape90";
    private static final String LIST_NAME = "splash_policy";
    private static final String PORTRAIT_0_STRING = "_portrait0";
    private static final String PORTRAIT_180_STRING = "_portrait180";
    private static final String SEPARATOR = "_";
    private static final String SPLASH_DIRNAME = "splash";
    private static final String SPLASH_FILE = "/data/bbkcore/android_SplashPolicy_splash_policy.xml";
    private static final String SPLASH_SWITCH = "splash_switch";
    private static final String SURFACE_DIRNAME = "splash2";
    private static final String TAB_FOR_PACKAGE = "tab";
    private static final String TAB_STRING = "_tab";
    private static final String TAG = "SplashStoreUtils";
    private static final String USER_STRING = "_u";
    private static final String WHITELIST_STRING = "whitelist";
    private int mBufferHeight;
    private int mBufferWidth;
    private AbsConfigurationManager mConfigurationManager;
    private ContentValuesList mContentValuesList;
    private Handler mHandler;
    private HardwareBuffer mHardwareBuffer;
    private int mOrientation;
    private WindowManagerService mService;
    private final Object mLock = new Object();
    private final File mSplashPicDir = new File(Environment.getDataSystemDirectory(), SPLASH_DIRNAME);
    private final List<String> mSavedPackages = new ArrayList();
    private String mPackageName = "";
    private int mUserId = 0;
    private String mActivityName = "";
    private int mTabId = -1;
    private String mSourcePkg = "def";
    private String mIntentForCaller = "def";
    private boolean mEnableCapByApp = false;
    private boolean mSplashSwitchOn = true;
    private final ArrayList<String> mBlackList = new ArrayList<>();
    private final ArrayList<String> mWhiteList = new ArrayList<>();
    private Set<String> mAllKeys = new HashSet();
    private HashMap<String, ContentValues> mContentList = new HashMap<>();
    private ConfigurationObserver mOnConfigChangeListener = new ConfigurationObserver() { // from class: com.android.server.wm.SplashStoreUtils.1
        public void onConfigChange(String file, String name) {
            try {
                if (SplashStoreUtils.this.mConfigurationManager == null) {
                    VSlog.d(SplashStoreUtils.TAG, "ConfigurationManager is null");
                } else {
                    SplashStoreUtils.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.SplashStoreUtils.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            SplashStoreUtils.this.updateContentList();
                            VSlog.d(SplashStoreUtils.TAG, "onConfigChange mContentList=" + SplashStoreUtils.this.mContentList + " mSplashSwitchOn=" + SplashStoreUtils.this.mSplashSwitchOn);
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    };
    private int mFoldState = -1;
    private List<String> mAppUsePicAsSplashList = new ArrayList<String>() { // from class: com.android.server.wm.SplashStoreUtils.3
        {
            add("com.tencent.mm");
            add("com.eg.android.AlipayGphone");
            add("com.tencent.mobileqq");
        }
    };
    private final HashMap<String, Integer> mAppTabId = new HashMap<>();
    private final File mSurfacePicDir = new File(Environment.getDataSystemDirectory(), SURFACE_DIRNAME);
    private VivoFrameworkFactory mVivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();

    SplashStoreUtils(WindowManagerService service) {
        this.mService = service;
        this.mHandler = service.getCaptureHanderInstance();
        listenForPackageRemoved();
        if (this.mVivoFrameworkFactory != null) {
            this.mConfigurationManager = this.mVivoFrameworkFactory.getConfigurationManager();
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.SplashStoreUtils.2
                @Override // java.lang.Runnable
                public void run() {
                    SplashStoreUtils.this.updateContentList();
                    SplashStoreUtils.this.mConfigurationManager.registerObserver(SplashStoreUtils.this.mContentValuesList, SplashStoreUtils.this.mOnConfigChangeListener);
                    VSlog.d(SplashStoreUtils.TAG, "init mContentList=" + SplashStoreUtils.this.mContentList + " mSplashSwitchOn=" + SplashStoreUtils.this.mSplashSwitchOn);
                }
            });
        }
        HashMap<String, Integer> initMap = readTabIdMap();
        if (initMap != null && !initMap.isEmpty()) {
            this.mAppTabId.putAll(initMap);
        }
        listAllPackage();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateContentList() {
        this.mContentValuesList = this.mConfigurationManager.getContentValuesList(SPLASH_FILE, LIST_NAME);
        try {
            String switchValue = this.mContentValuesList.getValue(SPLASH_SWITCH);
            if (switchValue != null) {
                this.mSplashSwitchOn = Boolean.parseBoolean(switchValue);
            }
            this.mContentList = this.mContentValuesList.getValues();
            this.mBlackList.clear();
            this.mWhiteList.clear();
            if (!this.mContentList.isEmpty()) {
                this.mAllKeys = this.mContentList.keySet();
                for (String key : this.mAllKeys) {
                    if (BLACKLIST_STRING.equals(this.mContentValuesList.getValue(key))) {
                        this.mBlackList.add(key);
                    } else if (WHITELIST_STRING.equals(this.mContentValuesList.getValue(key))) {
                        this.mWhiteList.add(key);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveSplash(String packageName, int orientation, int bufferWidth, int bufferHeight, HardwareBuffer graphicBuffer, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        synchronized (this.mLock) {
            this.mPackageName = packageName;
            this.mOrientation = orientation;
            this.mBufferWidth = bufferWidth;
            this.mBufferHeight = bufferHeight;
            this.mHardwareBuffer = graphicBuffer;
            this.mUserId = userId;
            this.mActivityName = clssName;
            this.mFoldState = foldState;
            this.mSourcePkg = sourcePkg;
            this.mIntentForCaller = intentForCaller;
            this.mEnableCapByApp = isCaptureEnabled;
            write(tabId);
        }
    }

    private void write(int tabId) {
        if (!createDirectory()) {
            VSlog.e(TAG, "Unable to create splash directory for user dir=" + getDirectory());
        }
        boolean failed = false;
        if (!writeInfo(tabId)) {
            failed = true;
        }
        if (!writeBuffer(tabId)) {
            failed = true;
        }
        if (failed) {
            VSlog.e(TAG, "SplashStoreUtils write failed!");
        }
        if (!this.mSavedPackages.contains(this.mPackageName)) {
            this.mSavedPackages.add(this.mPackageName);
        }
    }

    private boolean createDirectory() {
        if (this.mSplashPicDir.exists()) {
            FileUtils.setPermissions(this.mSplashPicDir, VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT, FileUtils.getUid(this.mSplashPicDir.getAbsolutePath()), FileUtils.getUid(this.mSplashPicDir.getAbsolutePath()));
            return true;
        }
        if (this.mSplashPicDir.mkdir()) {
            FileUtils.setPermissions(this.mSplashPicDir, VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT, FileUtils.getUid(this.mSplashPicDir.getAbsolutePath()), FileUtils.getUid(this.mSplashPicDir.getAbsolutePath()));
            return true;
        }
        return false;
    }

    private File getDirectory() {
        return this.mSplashPicDir;
    }

    private File getCapBitmapFile(String packageName, int tabId, String clssName, String rotation, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        String tmpFoldString = DEF_STRING;
        if (this.mFoldState == 1) {
            tmpFoldString = FOLDED_STRING;
        } else if (this.mFoldState == 2) {
            tmpFoldString = EXPAND_STRING;
        }
        if (isCaptureEnabled || isContactsProcInFold(packageName)) {
            return new File(getDirectory(), packageName + SEPARATOR + clssName + rotation + TAB_STRING + tabId + tmpFoldString + SEPARATOR + sourcePkg + SEPARATOR + intentForCaller + USER_STRING + userId + BITMAP_EXTENSION);
        }
        if (isFoldableDevice() || IVivoRatioControllerUtils.FLIP_DEVICE_SUPPORT) {
            return new File(getDirectory(), packageName + rotation + TAB_STRING + tabId + tmpFoldString + USER_STRING + userId + BITMAP_EXTENSION);
        }
        return new File(getDirectory(), packageName + rotation + TAB_STRING + tabId + USER_STRING + userId + BITMAP_EXTENSION);
    }

    private File getCapInfoFile(String packageName, int tabId, String clssName, String rotation, String sourcePkg, String intentForCaller, boolean isCaptureEnabled) {
        String tmpFoldString = DEF_STRING;
        if (this.mFoldState == 1) {
            tmpFoldString = FOLDED_STRING;
        } else if (this.mFoldState == 2) {
            tmpFoldString = EXPAND_STRING;
        }
        if (isCaptureEnabled || isContactsProcInFold(packageName)) {
            return new File(getDirectory(), packageName + SEPARATOR + clssName + rotation + TAB_STRING + tabId + tmpFoldString + SEPARATOR + sourcePkg + SEPARATOR + intentForCaller + DATA_EXTENSION);
        }
        if (isFoldableDevice() || IVivoRatioControllerUtils.FLIP_DEVICE_SUPPORT) {
            return new File(getDirectory(), packageName + rotation + TAB_STRING + tabId + tmpFoldString + DATA_EXTENSION);
        }
        return new File(getDirectory(), packageName + rotation + TAB_STRING + tabId + DATA_EXTENSION);
    }

    private boolean writeInfo(int tabId) throws IOException {
        File file;
        SplashInfo splashInfo = new SplashInfo(this.mOrientation, this.mBufferWidth, this.mBufferHeight);
        if (this.mOrientation == 1) {
            file = getCapInfoFile(this.mPackageName, tabId, this.mActivityName, LANDSCAPE_90_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp);
        } else {
            file = this.mOrientation == 3 ? getCapInfoFile(this.mPackageName, tabId, this.mActivityName, LANDSCAPE_270_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp) : this.mOrientation == 2 ? getCapInfoFile(this.mPackageName, tabId, this.mActivityName, PORTRAIT_180_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp) : getCapInfoFile(this.mPackageName, tabId, this.mActivityName, PORTRAIT_0_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp);
        }
        ObjectOutputStream fos = null;
        try {
            try {
                fos = new ObjectOutputStream(new FileOutputStream(file));
                fos.writeObject(splashInfo);
                try {
                    fos.close();
                } catch (Exception e) {
                    VSlog.e(TAG, "finally unable to close infoFile: " + file + " for: " + e);
                }
                VSlog.i(TAG, "writeInfo success: packageName=" + this.mPackageName + " orientation=" + this.mOrientation + " activityName=" + this.mActivityName);
                return true;
            } finally {
            }
        } catch (Exception e2) {
            VSlog.e(TAG, "Unable to write infoFile: " + file + " for: " + e2);
            if (fos == null) {
                return false;
            }
            try {
                fos.close();
                return false;
            } catch (Exception e3) {
                VSlog.e(TAG, "finally unable to close infoFile: " + file + " for: " + e3);
                return false;
            }
        }
    }

    private boolean writeBuffer(int tabId) throws Exception {
        boolean z;
        File file;
        Exception e;
        Bitmap bitmap = Bitmap.wrapHardwareBuffer(this.mHardwareBuffer, null);
        if (bitmap == null) {
            VSlog.e(TAG, "Invalid Splash hw bitmap");
            return false;
        }
        FileOutputStream fos = null;
        if (this.mOrientation == 1) {
            z = true;
            file = getCapBitmapFile(this.mPackageName, tabId, this.mActivityName, LANDSCAPE_90_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp, this.mUserId);
        } else {
            z = true;
            file = this.mOrientation == 3 ? getCapBitmapFile(this.mPackageName, tabId, this.mActivityName, LANDSCAPE_270_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp, this.mUserId) : this.mOrientation == 2 ? getCapBitmapFile(this.mPackageName, tabId, this.mActivityName, PORTRAIT_180_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp, this.mUserId) : getCapBitmapFile(this.mPackageName, tabId, this.mActivityName, PORTRAIT_0_STRING, this.mSourcePkg, this.mIntentForCaller, this.mEnableCapByApp, this.mUserId);
        }
        try {
            try {
                FileOutputStream fos2 = new FileOutputStream(file);
                try {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos2);
                    fos2.close();
                    try {
                        fos2.close();
                    } catch (Exception e2) {
                        VSlog.e(TAG, "finally unable to close bufferFile: " + file + " for: " + e2);
                    }
                    FileUtils.setPermissions(file, VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT, FileUtils.getUid(file.getAbsolutePath()), FileUtils.getUid(file.getAbsolutePath()));
                    VSlog.i(TAG, "writeBuffer success: packageName=" + this.mPackageName + " orientation=" + this.mOrientation);
                    return z;
                } catch (Exception e3) {
                    e = e3;
                    fos = fos2;
                    VSlog.e(TAG, "writeBuffer err: " + e);
                    if (fos != null) {
                        try {
                            fos.close();
                        } catch (Exception e4) {
                            VSlog.e(TAG, "finally unable to close bufferFile: " + file + " for: " + e4);
                        }
                    }
                    return false;
                } catch (Throwable th) {
                    fos = fos2;
                    e = th;
                    if (fos != null) {
                        try {
                            fos.close();
                            throw e;
                        } catch (Exception e5) {
                            VSlog.e(TAG, "finally unable to close bufferFile: " + file + " for: " + e5);
                            throw e;
                        }
                    }
                    throw e;
                }
            } catch (Throwable th2) {
                e = th2;
            }
        } catch (Exception e6) {
            e = e6;
        }
    }

    public Bitmap loadBitmap(String packageName, int orientation, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) throws Exception {
        try {
            try {
                synchronized (this.mLock) {
                    try {
                        this.mFoldState = foldState;
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inPreferredConfig = Bitmap.Config.HARDWARE;
                        File bitmapFile = orientation == 1 ? getCapBitmapFile(packageName, tabId, clssName, LANDSCAPE_90_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : orientation == 3 ? getCapBitmapFile(packageName, tabId, clssName, LANDSCAPE_270_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : orientation == 2 ? getCapBitmapFile(packageName, tabId, clssName, PORTRAIT_180_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : getCapBitmapFile(packageName, tabId, clssName, PORTRAIT_0_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId);
                        VSlog.w(TAG, " to load bitmapFile: " + bitmapFile);
                        if (!bitmapFile.exists()) {
                            VSlog.i(TAG, "load finally");
                            return null;
                        }
                        Bitmap bitmap = BitmapFactory.decodeFile(bitmapFile.getPath(), options);
                        if (bitmap == null) {
                            VSlog.w(TAG, "Failed to load bitmap: " + bitmapFile.getPath());
                            VSlog.i(TAG, "load finally");
                            return null;
                        }
                        VSlog.i(TAG, "load finally");
                        VSlog.i(TAG, "loadBitmap success: packageName=" + packageName + " orientation=" + orientation + " tabId=" + tabId);
                        return bitmap;
                    } catch (Throwable th) {
                        th = th;
                        while (true) {
                            try {
                                try {
                                    throw th;
                                } catch (Exception e) {
                                    e = e;
                                    VSlog.e(TAG, "loadBitmap failed ! to:" + packageName, e);
                                    VSlog.i(TAG, "load finally");
                                    return null;
                                }
                            } catch (Throwable th2) {
                                th = th2;
                            }
                        }
                    }
                }
            } catch (Exception e2) {
                e = e2;
            } catch (Throwable th3) {
                e = th3;
                VSlog.i(TAG, "load finally");
                throw e;
            }
        } catch (Throwable th4) {
            e = th4;
            VSlog.i(TAG, "load finally");
            throw e;
        }
    }

    public boolean loadExistBitmap(String packageName, int orientation, int tabId, int foldState, String clssName, String sourcePkg, String intentForCaller, boolean isCaptureEnabled, int userId) {
        try {
            this.mFoldState = foldState;
            File bitmapFile = orientation == 1 ? getCapBitmapFile(packageName, tabId, clssName, LANDSCAPE_90_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : orientation == 3 ? getCapBitmapFile(packageName, tabId, clssName, LANDSCAPE_270_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : orientation == 2 ? getCapBitmapFile(packageName, tabId, clssName, PORTRAIT_180_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId) : getCapBitmapFile(packageName, tabId, clssName, PORTRAIT_0_STRING, sourcePkg, intentForCaller, isCaptureEnabled, userId);
            VSlog.w(TAG, " to load bitmapFile: " + bitmapFile);
            if (bitmapFile.exists()) {
                VSlog.i(TAG, "loadExistBitmap success: packageName=" + packageName + " orientation=" + orientation + " tabId=" + tabId);
                return true;
            }
            VSlog.i(TAG, "load finally");
            VSlog.i(TAG, "loadExistBitmap no file: packageName=" + packageName + " orientation=" + orientation + " tabId=" + tabId);
            return false;
        } catch (Exception e) {
            VSlog.e(TAG, "loadExistBitmap failed ! to:" + packageName, e);
            return false;
        } finally {
            VSlog.i(TAG, "load finally");
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:61:0x00ef A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public com.android.server.wm.SplashStoreUtils.SplashInfo loadInfo(java.lang.String r15, int r16, int r17, java.lang.String r18, java.lang.String r19, java.lang.String r20, boolean r21) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 263
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.SplashStoreUtils.loadInfo(java.lang.String, int, int, java.lang.String, java.lang.String, java.lang.String, boolean):com.android.server.wm.SplashStoreUtils$SplashInfo");
    }

    public void deleteSplash(final String packageName, final boolean exceptAppUsePicAsSplash) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.SplashStoreUtils$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$deleteSplash$0(packageName, exceptAppUsePicAsSplash);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:28:0x004e A[Catch: all -> 0x00a6, TryCatch #1 {, blocks: (B:8:0x000d, B:11:0x0018, B:13:0x001c, B:15:0x0020, B:17:0x0026, B:19:0x002c, B:21:0x0036, B:26:0x0046, B:28:0x004e, B:29:0x0053, B:31:0x005d, B:33:0x0060, B:35:0x0064, B:37:0x006a, B:39:0x0070, B:41:0x007a, B:46:0x008a, B:47:0x00a4, B:45:0x0082, B:25:0x003e), top: B:54:0x000d, inners: #0, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:46:0x008a A[Catch: all -> 0x00a6, TryCatch #1 {, blocks: (B:8:0x000d, B:11:0x0018, B:13:0x001c, B:15:0x0020, B:17:0x0026, B:19:0x002c, B:21:0x0036, B:26:0x0046, B:28:0x004e, B:29:0x0053, B:31:0x005d, B:33:0x0060, B:35:0x0064, B:37:0x006a, B:39:0x0070, B:41:0x007a, B:46:0x008a, B:47:0x00a4, B:45:0x0082, B:25:0x003e), top: B:54:0x000d, inners: #0, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:56:0x005d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* renamed from: deleteSplashExecute, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$deleteSplash$0(java.lang.String r10, boolean r11) {
        /*
            r9 = this;
            if (r11 == 0) goto La
            r0 = 1
            boolean r0 = r9.isFileForAppUsePicAsSplash(r10, r0)
            if (r0 == 0) goto La
            return
        La:
            java.lang.Object r0 = r9.mLock
            monitor-enter(r0)
            java.io.File r1 = r9.getDirectory()     // Catch: java.lang.Throwable -> La6
            java.io.File[] r2 = r1.listFiles()     // Catch: java.lang.Throwable -> La6
            r3 = 0
            if (r2 == 0) goto L46
            int r4 = r2.length     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            r5 = r3
        L1a:
            if (r5 >= r4) goto L3c
            r6 = r2[r5]     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            if (r6 == 0) goto L39
            boolean r7 = r6.isFile()     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            if (r7 == 0) goto L39
            boolean r7 = r6.exists()     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            if (r7 == 0) goto L39
            java.lang.String r7 = r6.getName()     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            boolean r7 = r7.contains(r10)     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
            if (r7 == 0) goto L39
            r6.delete()     // Catch: java.lang.Exception -> L3d java.lang.Throwable -> La6
        L39:
            int r5 = r5 + 1
            goto L1a
        L3c:
            goto L46
        L3d:
            r4 = move-exception
            java.lang.String r5 = "SplashStoreUtils"
            java.lang.String r6 = "deleteSplash fail, for: "
            vivo.util.VSlog.e(r5, r6, r4)     // Catch: java.lang.Throwable -> La6
        L46:
            java.util.List<java.lang.String> r4 = r9.mSavedPackages     // Catch: java.lang.Throwable -> La6
            boolean r4 = r4.contains(r10)     // Catch: java.lang.Throwable -> La6
            if (r4 == 0) goto L53
            java.util.List<java.lang.String> r4 = r9.mSavedPackages     // Catch: java.lang.Throwable -> La6
            r4.remove(r10)     // Catch: java.lang.Throwable -> La6
        L53:
            java.io.File r4 = r9.getSurfaceDirectory()     // Catch: java.lang.Throwable -> La6
            java.io.File[] r5 = r4.listFiles()     // Catch: java.lang.Throwable -> La6
            if (r5 == 0) goto L8a
            int r6 = r5.length     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
        L5e:
            if (r3 >= r6) goto L80
            r7 = r5[r3]     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
            if (r7 == 0) goto L7d
            boolean r8 = r7.isFile()     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
            if (r8 == 0) goto L7d
            boolean r8 = r7.exists()     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
            if (r8 == 0) goto L7d
            java.lang.String r8 = r7.getName()     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
            boolean r8 = r8.contains(r10)     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
            if (r8 == 0) goto L7d
            r7.delete()     // Catch: java.lang.Exception -> L81 java.lang.Throwable -> La6
        L7d:
            int r3 = r3 + 1
            goto L5e
        L80:
            goto L8a
        L81:
            r3 = move-exception
            java.lang.String r6 = "SplashStoreUtils"
            java.lang.String r7 = "deleteSurfaceSplash fail, for: "
            vivo.util.VSlog.e(r6, r7, r3)     // Catch: java.lang.Throwable -> La6
        L8a:
            java.lang.String r3 = "SplashStoreUtils"
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La6
            r6.<init>()     // Catch: java.lang.Throwable -> La6
            java.lang.String r7 = "deleteSplash success. packageName："
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Throwable -> La6
            java.lang.StringBuilder r6 = r6.append(r10)     // Catch: java.lang.Throwable -> La6
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Throwable -> La6
            vivo.util.VSlog.i(r3, r6)     // Catch: java.lang.Throwable -> La6
            monitor-exit(r0)     // Catch: java.lang.Throwable -> La6
            return
        La6:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> La6
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.SplashStoreUtils.lambda$deleteSplash$0(java.lang.String, boolean):void");
    }

    private boolean isFileForAppUsePicAsSplash(String fileName, boolean includeWechat) {
        if (fileName == null) {
            return false;
        }
        for (String packageName : this.mAppUsePicAsSplashList) {
            if (fileName.contains(packageName)) {
                if (!includeWechat && fileName.contains("com.tencent.mm")) {
                    return false;
                }
                return true;
            }
        }
        return false;
    }

    public void clearAllCapFiles(final boolean exceptAppUsePicAsSplash, final boolean includeWechat) {
        if (!exceptAppUsePicAsSplash) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.SplashStoreUtils$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$clearAllCapFiles$1();
                }
            });
        } else {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.SplashStoreUtils$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$clearAllCapFiles$2(includeWechat, exceptAppUsePicAsSplash);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$clearAllCapFiles$2(boolean includeWechat, boolean exceptAppUsePicAsSplash) throws Throwable {
        String fileName;
        String fileName2;
        synchronized (this.mLock) {
            try {
                File root = getDirectory();
                File[] files = root.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f != null && f.isFile() && f.exists() && (fileName2 = f.getName()) != null && fileName2.contains(SEPARATOR)) {
                            String packageName = fileName2.substring(0, fileName2.indexOf(SEPARATOR));
                            if (!isFileForAppUsePicAsSplash(packageName, includeWechat)) {
                                try {
                                    f.delete();
                                } catch (Exception e) {
                                    VSlog.e(TAG, "clearAllFiles fail,  for: ", e);
                                }
                                if (this.mSavedPackages.contains(packageName)) {
                                    this.mSavedPackages.remove(packageName);
                                }
                            }
                        }
                    }
                }
                File surfaceRoot = getSurfaceDirectory();
                File[] surfaceFiles = surfaceRoot.listFiles();
                if (surfaceFiles != null) {
                    for (File f2 : surfaceFiles) {
                        if (f2 != null && f2.isFile() && f2.exists() && (fileName = f2.getName()) != null && fileName.contains(SEPARATOR) && !isFileForAppUsePicAsSplash(fileName.substring(0, fileName.indexOf(SEPARATOR)), includeWechat)) {
                            try {
                                f2.delete();
                            } catch (Exception e2) {
                                VSlog.e(TAG, "startingSurface clearAllFiles fail,  for: ", e2);
                            }
                        }
                    }
                }
            } catch (Throwable th) {
                th = th;
                while (true) {
                    try {
                        throw th;
                    } catch (Throwable th2) {
                        th = th2;
                    }
                }
            }
        }
        VSlog.i(TAG, "clearAllFiles success. exceptAppUsePicAsSplash:" + exceptAppUsePicAsSplash + " includeWechat:" + includeWechat);
    }

    /* JADX WARN: Removed duplicated region for block: B:21:0x004b A[Catch: all -> 0x0076, TryCatch #1 {, blocks: (B:4:0x0003, B:6:0x000e, B:8:0x0012, B:10:0x001a, B:12:0x0020, B:14:0x002d, B:17:0x0032, B:18:0x0039, B:19:0x003c, B:21:0x004b, B:23:0x004e, B:25:0x0056, B:27:0x005c, B:30:0x0061, B:31:0x0069, B:32:0x006c, B:33:0x0074), top: B:40:0x0003, inners: #0, #2 }] */
    /* JADX WARN: Removed duplicated region for block: B:32:0x006c A[Catch: all -> 0x0076, TryCatch #1 {, blocks: (B:4:0x0003, B:6:0x000e, B:8:0x0012, B:10:0x001a, B:12:0x0020, B:14:0x002d, B:17:0x0032, B:18:0x0039, B:19:0x003c, B:21:0x004b, B:23:0x004e, B:25:0x0056, B:27:0x005c, B:30:0x0061, B:31:0x0069, B:32:0x006c, B:33:0x0074), top: B:40:0x0003, inners: #0, #2 }] */
    /* renamed from: clearAllCapFilesExecute, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$clearAllCapFiles$1() {
        /*
            r11 = this;
            java.lang.Object r0 = r11.mLock
            monitor-enter(r0)
            java.io.File r1 = r11.getDirectory()     // Catch: java.lang.Throwable -> L76
            java.io.File[] r2 = r1.listFiles()     // Catch: java.lang.Throwable -> L76
            r3 = 0
            if (r2 == 0) goto L3c
            int r4 = r2.length     // Catch: java.lang.Throwable -> L76
            r5 = r3
        L10:
            if (r5 >= r4) goto L3c
            r6 = r2[r5]     // Catch: java.lang.Throwable -> L76
            boolean r7 = r6.isFile()     // Catch: java.lang.Throwable -> L76
            if (r7 == 0) goto L39
            boolean r7 = r6.exists()     // Catch: java.lang.Throwable -> L76
            if (r7 == 0) goto L39
            java.lang.String r7 = "tab.data"
            java.lang.String r8 = r6.getName()     // Catch: java.lang.Throwable -> L76
            boolean r7 = r7.equals(r8)     // Catch: java.lang.Throwable -> L76
            if (r7 != 0) goto L39
            r6.delete()     // Catch: java.lang.Exception -> L31 java.lang.Throwable -> L76
            goto L39
        L31:
            r7 = move-exception
            java.lang.String r8 = "SplashStoreUtils"
            java.lang.String r9 = "clearAllFiles fail,  for: "
            vivo.util.VSlog.e(r8, r9, r7)     // Catch: java.lang.Throwable -> L76
        L39:
            int r5 = r5 + 1
            goto L10
        L3c:
            java.util.List<java.lang.String> r4 = r11.mSavedPackages     // Catch: java.lang.Throwable -> L76
            r4.clear()     // Catch: java.lang.Throwable -> L76
            java.io.File r4 = r11.getSurfaceDirectory()     // Catch: java.lang.Throwable -> L76
            java.io.File[] r5 = r4.listFiles()     // Catch: java.lang.Throwable -> L76
            if (r5 == 0) goto L6c
            int r6 = r5.length     // Catch: java.lang.Throwable -> L76
        L4c:
            if (r3 >= r6) goto L6c
            r7 = r5[r3]     // Catch: java.lang.Throwable -> L76
            boolean r8 = r7.isFile()     // Catch: java.lang.Throwable -> L76
            if (r8 == 0) goto L69
            boolean r8 = r7.exists()     // Catch: java.lang.Throwable -> L76
            if (r8 == 0) goto L69
            r7.delete()     // Catch: java.lang.Exception -> L60 java.lang.Throwable -> L76
            goto L69
        L60:
            r8 = move-exception
            java.lang.String r9 = "SplashStoreUtils"
            java.lang.String r10 = "startingSurface clearAllFiles fail,  for: "
            vivo.util.VSlog.e(r9, r10, r8)     // Catch: java.lang.Throwable -> L76
        L69:
            int r3 = r3 + 1
            goto L4c
        L6c:
            java.lang.String r3 = "SplashStoreUtils"
            java.lang.String r6 = "clearAllFiles success."
            vivo.util.VSlog.i(r3, r6)     // Catch: java.lang.Throwable -> L76
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L76
            return
        L76:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L76
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.SplashStoreUtils.lambda$clearAllCapFiles$1():void");
    }

    private void listAllPackage() {
        synchronized (this.mLock) {
            this.mSavedPackages.clear();
            File root = getDirectory();
            File[] files = root.listFiles();
            if (files != null) {
                try {
                    for (File f : files) {
                        if (f != null && f.isFile() && f.exists() && !"tab.data".equals(f.getName())) {
                            String fileName = f.getName();
                            String packageName = fileName.substring(0, fileName.indexOf(SEPARATOR));
                            if (!this.mSavedPackages.contains(packageName)) {
                                this.mSavedPackages.add(packageName);
                            }
                        }
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "listAllPackage fail, for: ", e);
                }
                VSlog.i(TAG, "listAllPackage success. pack size:" + this.mSavedPackages.size());
            } else {
                VSlog.i(TAG, "listAllPackage success. pack size:" + this.mSavedPackages.size());
            }
        }
    }

    private void listenForPackageRemoved() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addDataScheme("package");
        this.mService.mContext.registerReceiverAsUser(new BroadcastReceiver() { // from class: com.android.server.wm.SplashStoreUtils.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                char c;
                String packageName;
                String action = intent.getAction();
                VSlog.d(SplashStoreUtils.TAG, "receive PackageRemoved!");
                if (action == null) {
                }
                switch (action.hashCode()) {
                    case 525384130:
                        if (action.equals("android.intent.action.PACKAGE_REMOVED")) {
                            c = 0;
                            break;
                        }
                    default:
                        c = 65535;
                        break;
                }
                switch (c) {
                    case 0:
                        Uri uri = intent.getData();
                        if (uri != null && (packageName = uri.getSchemeSpecificPart()) != null) {
                            SplashStoreUtils.this.lambda$deleteSplash$0(packageName, false);
                            break;
                        }
                        break;
                }
            }
        }, UserHandle.ALL, intentFilter, null, this.mHandler, 2);
    }

    public boolean isSplashSwitchOn() {
        return this.mSplashSwitchOn;
    }

    public ArrayList<String> getBlackSplashList() {
        return this.mBlackList;
    }

    public ArrayList<String> getWhiteSplashList() {
        return this.mWhiteList;
    }

    public static class SplashInfo implements Serializable {
        private static final long serialVersionUID = 897132;
        int bufferHeight;
        int bufferWidth;
        int orientation;

        SplashInfo(int orientation, int bufferWidth, int bufferHeight) {
            this.orientation = orientation;
            this.bufferWidth = bufferWidth;
            this.bufferHeight = bufferHeight;
        }

        public String toString() {
            return "SplashInfo : orientation=" + this.orientation + ", bufferWidth=" + this.bufferWidth + ", bufferHeight=" + this.bufferHeight;
        }
    }

    public void setColdStartCurrentTab(String packageName, String className, int currentTabIndex) {
        synchronized (this.mAppTabId) {
            VSlog.i(TAG, "setColdStartCurrentTab begin packageName=" + packageName + " currentTabIndex=" + currentTabIndex);
            this.mAppTabId.put(packageName, Integer.valueOf(currentTabIndex));
            writeTabIdForPackage();
        }
    }

    public int getTabIdForPackage(String packageName) {
        synchronized (this.mAppTabId) {
            VSlog.i(TAG, "getTabIdForPackage  packageName=" + packageName + " mAppTabId.size=" + this.mAppTabId.size());
            if (packageName == null || this.mAppTabId.isEmpty() || !this.mAppTabId.containsKey(packageName)) {
                return -1;
            }
            VSlog.i(TAG, "getTabIdForPackage  p2:" + this.mAppTabId.get(packageName));
            return this.mAppTabId.get(packageName).intValue();
        }
    }

    void writeTabIdForPackage() {
        synchronized (this.mAppTabId) {
            File file = getTabIdStoreFile();
            ObjectOutputStream fos = null;
            try {
                try {
                    fos = new ObjectOutputStream(new FileOutputStream(file));
                    fos.writeObject(this.mAppTabId);
                } catch (Exception e) {
                    VSlog.e(TAG, "writeTabIdForPackage Unable to write tabFile: " + file + " for: " + e);
                    if (fos != null) {
                        try {
                            fos.close();
                        } catch (Exception e2) {
                            VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e2);
                            return;
                        }
                    }
                }
                try {
                    fos.close();
                } catch (Exception e3) {
                    VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e3);
                    return;
                }
            } catch (Throwable e4) {
                if (fos != null) {
                    try {
                        fos.close();
                    } catch (Exception e5) {
                        VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e5);
                        return;
                    }
                }
                throw e4;
            }
        }
        VSlog.i(TAG, "writeTabIdForPackage success");
    }

    HashMap<String, Integer> readTabIdMap() {
        Object tabIdMap;
        ObjectInputStream ois = null;
        synchronized (this.mAppTabId) {
            File file = getTabIdStoreFile();
            try {
                try {
                    ois = new ObjectInputStream(new FileInputStream(file));
                    tabIdMap = ois.readObject();
                    try {
                        ois.close();
                    } catch (Exception e) {
                        VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e);
                        return null;
                    }
                } catch (Exception e2) {
                    VSlog.e(TAG, "readTabIdMap Unable to read tabFile: " + file + " for: " + e2);
                    if (ois != null) {
                        try {
                            ois.close();
                        } catch (Exception e3) {
                            VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e3);
                            return null;
                        }
                    }
                    return null;
                }
            } catch (Throwable e4) {
                if (ois != null) {
                    try {
                        ois.close();
                    } catch (Exception e5) {
                        VSlog.e(TAG, "finally unable to close tabFile: " + file + " for: " + e5);
                        return null;
                    }
                }
                throw e4;
            }
        }
        VSlog.i(TAG, "readTabIdMap success: ");
        return (HashMap) tabIdMap;
    }

    private File getTabIdStoreFile() {
        return new File(getDirectory(), "tab.data");
    }

    public boolean ifPackageHasPic(String packageName) {
        boolean zContains;
        synchronized (this.mLock) {
            zContains = this.mSavedPackages.contains(packageName);
        }
        return zContains;
    }

    static boolean isFoldableDevice() {
        return IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT;
    }

    private boolean isContactsProcInFold(String pkg) {
        return IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT && "com.android.contacts".equals(pkg);
    }

    private File getSurfaceDirectory() {
        return this.mSurfacePicDir;
    }
}
