package com.android.server.wallpaper;

import android.R;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.WallpaperInfo;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Debug;
import android.os.FileUtils;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Looper;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.android.internal.app.IBatteryStats;
import com.android.modules.utils.TypedXmlPullParser;
import com.android.modules.utils.TypedXmlSerializer;
import com.android.server.DisplayThread;
import com.android.server.IVivoQosInjector;
import com.android.server.VivoSystemServiceFactory;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wallpaper.WallpaperManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.security.client.VivoPermissionManager;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.function.Consumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.themeicon.AbsThemeIconManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWallpaperManagerServiceImpl implements IVivoWallpaperManagerService {
    private static final String CROP_CACHE_DIR = "/data/bbkcore/bbkthemeres/crop/";
    private static final int FOLDER_USER_MASK = 1073741824;
    private static final int FOLDER_USER_SHIFT = 30;
    static final String TAG = "VivoWallpaperManagerServiceImpl";
    private static final int WALLPAPER_TYPE_LOCK_JINGSHEN = 32;
    private boolean mColortoneEnabledSetting;
    private Context mContext;
    int mCount;
    private HandlerThread mHandlerThread;
    int mLastFromTheme;
    WallpaperInfo mLastWi;
    private MultiWallpaperController mMultiWallpaperController;
    private IVivoQosInjector mQosInjector;
    private SettingsObserver mSettingsObserver;
    WallpaperColorToneJudger mWallpaperColorToneJudger;
    private WallpaperManagerService mWallpaperManagerService;
    static final boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final boolean FOLDABLE = "foldable".equals(FtDeviceInfo.getDeviceType());
    private static final boolean XFLIP = "flip".equals(FtDeviceInfo.getDeviceType());
    private static final IBinder sFlinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
    private int mNoteUid = -1;
    private boolean mFoldable = true;
    private int mFoldScreenSecondaryWidth = -1;
    private int mFoldScreenSecondaryHeight = -1;
    public Runnable mSafeCheck = new Runnable() { // from class: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.1
        @Override // java.lang.Runnable
        public void run() {
            UserHandle.getCallingUserId();
            synchronized (VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mLock) {
                WallpaperData wallpaper = VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mLastWallpaper;
                if (wallpaper == null || wallpaper.connection == null || wallpaper.connection.mService == null) {
                    VSlog.w(VivoWallpaperManagerServiceImpl.TAG, "mSafeCheck works!");
                    WallpaperData fallback = new WallpaperData(wallpaper != null ? wallpaper.userId : VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mCurrentUserId, 2);
                    VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mWallpaperDataParser.ensureSaneWallpaperData(fallback);
                    VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.bindWallpaperComponentLocked(VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mImageWallpaper, true, false, fallback, (IRemoteCallback) null);
                }
            }
        }
    };
    boolean IS_DEBUG = SystemProperties.get("persist.colortone.debug", "false").equals("true");
    String mLastWallpaperPkg = "";
    private AbsThemeIconManager mThemeIconManager = null;
    private boolean isSupportThemeCustom = false;

    public VivoWallpaperManagerServiceImpl(WallpaperManagerService wallpaperMgrService, Context context) {
        if (wallpaperMgrService == null) {
            VSlog.i(TAG, "container is " + wallpaperMgrService);
        }
        this.mWallpaperManagerService = wallpaperMgrService;
        this.mContext = context;
        this.mWallpaperColorToneJudger = new WallpaperColorToneJudger();
        initThemeCustom();
        if (isFoldable() || useMultiService()) {
            DeviceStateManager deviceStateManager = (DeviceStateManager) context.getSystemService(DeviceStateManager.class);
            deviceStateManager.registerCallback(new HandlerExecutor(DisplayThread.getHandler()), new DeviceStateManager.FoldStateListener(this.mContext, new Consumer() { // from class: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$new$0((Boolean) obj);
                }
            }));
            setFoldScreenSecondarySize(context);
        }
        this.mMultiWallpaperController = new MultiWallpaperController(this.mWallpaperManagerService, this.mContext);
        VivoSystemServiceFactory vivoSystemServiceFactory = VivoSystemServiceFactory.getSystemServiceFactoryImpl();
        if (vivoSystemServiceFactory != null) {
            this.mQosInjector = vivoSystemServiceFactory.createVivoQosInjector();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(Boolean folded) {
        setDeviceFolded(folded.booleanValue());
    }

    public void dummy() {
    }

    public void systemReady() {
        if (FtFeature.isFeatureSupport("vivo.software.colortone")) {
            this.mSettingsObserver = new SettingsObserver(this.mContext.getMainThreadHandler());
            ContentResolver resolver = this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("pref_replace_icon"), true, this.mSettingsObserver, -1);
            int defValue = getDefValue();
            this.mColortoneEnabledSetting = Settings.System.getIntForUser(resolver, "pref_replace_icon", defValue, -2) != 0;
            if (DEBUG) {
                VSlog.d("colortone", "mColortoneEnabledSetting 001 = " + this.mColortoneEnabledSetting);
            }
        }
    }

    private int getDefValue() {
        int firstSdk = Build.VERSION.DEVICE_INITIAL_SDK_INT;
        int curSdk = Build.VERSION.SDK_INT;
        if (firstSdk == curSdk) {
            return 0;
        }
        return 1;
    }

    public void safeCheck(boolean forPost) {
        this.mContext.getMainThreadHandler().removeCallbacks(this.mSafeCheck);
        if (forPost && !useMultiService()) {
            this.mContext.getMainThreadHandler().postDelayed(this.mSafeCheck, 10000L);
        }
    }

    public void sysWallpaperChanged(WallpaperData wallpaper) throws Exception {
        adjustWallpaperWidth(wallpaper, 0);
        judgeColorTone(wallpaper);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            synchronized (VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mLock) {
                ContentResolver resolver = VivoWallpaperManagerServiceImpl.this.mContext.getContentResolver();
                VivoWallpaperManagerServiceImpl.this.mColortoneEnabledSetting = Settings.System.getIntForUser(resolver, "pref_replace_icon", 0, -2) != 0;
                if (VivoWallpaperManagerServiceImpl.DEBUG) {
                    VSlog.d("colortone", "mColortoneEnabledSetting = " + VivoWallpaperManagerServiceImpl.this.mColortoneEnabledSetting);
                }
                Settings.System.putIntForUser(resolver, "setting_from_theme", VivoWallpaperManagerServiceImpl.this.mLastFromTheme, -2);
                VivoWallpaperManagerServiceImpl.this.judgeColorTone((WallpaperData) VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mWallpaperMap.get(0));
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:48:0x015c A[Catch: all -> 0x0173, OutOfMemoryError -> 0x0175, TRY_LEAVE, TryCatch #0 {OutOfMemoryError -> 0x0175, blocks: (B:25:0x00c0, B:27:0x00d6, B:29:0x00da, B:33:0x0130, B:44:0x0146, B:45:0x014a, B:43:0x0142, B:46:0x014b, B:48:0x015c), top: B:76:0x00c0, outer: #3 }] */
    /* JADX WARN: Removed duplicated region for block: B:64:0x0190  */
    /* JADX WARN: Removed duplicated region for block: B:67:0x0199  */
    /* JADX WARN: Removed duplicated region for block: B:71:0x01d8  */
    /* JADX WARN: Removed duplicated region for block: B:72:0x01df  */
    /* JADX WARN: Removed duplicated region for block: B:73:0x01e6  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x01ec  */
    /* JADX WARN: Removed duplicated region for block: B:88:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void judgeColorTone(com.android.server.wallpaper.WallpaperData r18) throws java.lang.Exception {
        /*
            Method dump skipped, instructions count: 512
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.judgeColorTone(com.android.server.wallpaper.WallpaperData):void");
    }

    public void updateLastWi(WallpaperInfo lastWi) {
        this.mLastWi = lastWi;
        notifyWallpaperChanged();
        if (this.mQosInjector != null) {
            this.mQosInjector.notifyWallpaperChanged(lastWi);
        }
    }

    public WallpaperInfo getLastWi() {
        return this.mLastWi;
    }

    public void adjustWallpaperWidth(WallpaperData wallpaper, int displayId) {
        Bitmap mBitmap = null;
        DisplayMetrics displayMetrics = new DisplayMetrics();
        this.mContext.getDisplay().getRealMetrics(displayMetrics);
        int screenWidth = displayMetrics.widthPixels;
        int screenHeight = displayMetrics.heightPixels;
        if (screenWidth > screenHeight) {
            screenWidth = screenHeight;
            screenHeight = screenWidth;
        }
        if (wallpaper == null) {
            return;
        }
        if (0 == 0) {
            String path = WallpaperUtils.getWallpaperDir(wallpaper.userId).getAbsolutePath() + "/wallpaper_orig";
            File file = new File(path);
            if (!file.exists()) {
                mBitmap = BitmapFactory.decodeResource(this.mContext.getResources(), R.drawable.decor_close_button_dark);
            } else {
                mBitmap = BitmapFactory.decodeFile(path);
            }
        }
        if (mBitmap == null) {
            return;
        }
        int bmpWidth = mBitmap.getWidth();
        int bmpHeight = mBitmap.getHeight();
        if (mBitmap != null && !mBitmap.isRecycled()) {
            mBitmap.recycle();
        }
        if (bmpHeight == screenHeight && bmpWidth == screenWidth) {
            setWallpaperPortraitFlag(0);
            VSlog.w(TAG, "Wallpaper width equals screen width!!!");
        } else {
            setWallpaperPortraitFlag(1);
        }
    }

    private void setWallpaperPortraitFlag(int portrait) {
        long origId = Binder.clearCallingIdentity();
        try {
            Settings.System.putInt(this.mContext.getContentResolver(), SceneConstants.CameraModuleId.PORTRAIT_ID, portrait);
        } finally {
            Binder.restoreCallingIdentity(origId);
        }
    }

    public void loadSettingsForWpNullCmp(WallpaperData wallpaper, ComponentName defaultCmp) {
        if (DEBUG) {
            VSlog.d(TAG, "nextWallpaperComponent get form parser = " + wallpaper.nextWallpaperComponent + " mDefaultWallpaperComponent = " + defaultCmp);
        }
        if ((wallpaper.getWallpaperFile() != null && wallpaper.getWallpaperFile().exists()) || defaultCmp == null) {
            wallpaper.nextWallpaperComponent = this.mWallpaperManagerService.mImageWallpaper;
        }
    }

    public boolean judgeShouldBeSuccessForSettingsRestored(WallpaperData wallpaper, ComponentName defaultCmp) {
        return wallpaper.nextWallpaperComponent == null && defaultCmp != null;
    }

    private HandlerThread getThreadForConnect() {
        if (this.mHandlerThread == null) {
            this.mHandlerThread = new HandlerThread("WallpaperMSThread");
            this.mHandlerThread.start();
        }
        return this.mHandlerThread;
    }

    public boolean bindServiceWithHandler(Intent intent, WallpaperManagerService.WallpaperConnection connection, int serviceUserId) {
        return this.mContext.bindServiceAsUser(intent, connection, 570429441, getThreadForConnect().getThreadHandler(), new UserHandle(serviceUserId));
    }

    public boolean checkVivoSetWallPermissionPermission() {
        return VivoPermissionManager.checkCallingVivoPermission("android.permission.SET_WALLPAPER");
    }

    public void noteWallpaper(int userId) {
        WallpaperInfo wallpaperInfo;
        int noteUid = 0;
        try {
            WallpaperData bwallpaper = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(userId);
            if (bwallpaper != null && bwallpaper.connection != null && (wallpaperInfo = bwallpaper.connection.mInfo) != null && wallpaperInfo.getServiceInfo() != null) {
                noteUid = wallpaperInfo.getServiceInfo().applicationInfo.uid;
            }
            if (this.mNoteUid != noteUid) {
                this.mNoteUid = noteUid;
                IBatteryStats.Stub.asInterface(ServiceManager.getService("batterystats"));
            }
        } catch (Exception e) {
            VSlog.e(TAG, "notePem:", e);
        }
    }

    private void notifyWallpaperChanged() {
        String newWallpaperPkg = "com.android.systemui";
        if (this.mLastWi != null) {
            newWallpaperPkg = this.mLastWi.getPackageName();
        }
        if (newWallpaperPkg != null && !newWallpaperPkg.equals(this.mLastWallpaperPkg)) {
            this.mLastWallpaperPkg = newWallpaperPkg;
            if (sFlinger != null) {
                Parcel data = Parcel.obtain();
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeString(newWallpaperPkg);
                try {
                    try {
                        sFlinger.transact(31503, data, null, 1);
                    } catch (Exception e) {
                        VSlog.w(TAG, "Failed to notifyWallpaperChanged to SurfaceFlinger");
                    }
                } finally {
                    data.recycle();
                }
            }
        }
    }

    public long getWallpaperFileLastModifyTime(String callingPkg, int which, int wallpaperUserId) {
        File wallpaperFile = getWallpaperFile(callingPkg, null, which, wallpaperUserId);
        if (wallpaperFile != null) {
            return wallpaperFile.lastModified();
        }
        return -1L;
    }

    public void setWallpaperFileLastModifyTime(String callingPkg, int which, int wallpaperUserId, long modifyTime) {
        File wallpaperFile = getWallpaperFile(callingPkg, null, which, wallpaperUserId);
        if (wallpaperFile != null) {
            wallpaperFile.setLastModified(modifyTime);
        }
    }

    public File getWallpaperFile(String callingPkg, String callingFeatureId, int which, int wallpaperUserId) {
        int hasPrivilege = this.mContext.checkCallingOrSelfPermission("android.permission.READ_WALLPAPER_INTERNAL");
        if (hasPrivilege != 0) {
            ((StorageManager) this.mContext.getSystemService(StorageManager.class)).checkPermissionReadImages(true, Binder.getCallingPid(), Binder.getCallingUid(), callingPkg, callingFeatureId);
        }
        int wallpaperUserId2 = ActivityManager.handleIncomingUser(Binder.getCallingPid(), Binder.getCallingUid(), wallpaperUserId, false, true, "getWallpaper", null);
        if (which != 1 && which != 2) {
            throw new IllegalArgumentException("Must specify exactly one kind of wallpaper to read");
        }
        synchronized (this.mWallpaperManagerService.mLock) {
            WallpaperData wallpaper = this.mWallpaperManagerService.getCurrentWallpaperData(which, wallpaperUserId2);
            if (wallpaper == null) {
                return null;
            }
            if (!wallpaper.getCropFile().exists()) {
                return null;
            }
            return wallpaper.getCropFile();
        }
    }

    private void initThemeCustom() {
        AbsThemeIconManager themeIconManager;
        try {
            if (this.mThemeIconManager == null) {
                if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
                    themeIconManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getThemeIconManager();
                } else {
                    themeIconManager = null;
                }
                this.mThemeIconManager = themeIconManager;
            }
            String mOsName = FtBuild.getOsName();
            String mOsVersion = FtBuild.getOsVersion();
            if (mOsName != null && mOsVersion != null) {
                this.isSupportThemeCustom = "Funtouch".equals(mOsName) && Float.valueOf(mOsVersion).floatValue() >= 13.0f;
            }
            VLog.i(TAG, "initThemeCustom, isSupportThemeCustom = " + this.isSupportThemeCustom);
        } catch (Exception e) {
            VLog.e(TAG, "initThemeCustom error " + e);
        }
    }

    public void pickColorForThemeCustom(Bitmap bitmap, int which) {
        long origId = Binder.clearCallingIdentity();
        try {
            try {
                if (this.isSupportThemeCustom && this.mThemeIconManager != null && bitmap != null) {
                    boolean z = true;
                    if (which == 1 || which == 3) {
                        int systemColorMode = this.mThemeIconManager.getSystemColorMode();
                        int systemColorPreMode = this.mThemeIconManager.getSystemColorPreMode();
                        boolean isInPickSystemColorMode = systemColorMode == 1 || systemColorMode == 3 || (systemColorMode == 0 && (systemColorPreMode == 1 || systemColorPreMode == 3));
                        if (this.mThemeIconManager.getIconColorMode() != 1) {
                            z = false;
                        }
                        boolean isInPickIconColorMode = z;
                        boolean pickColorForSystem = isInPickSystemColorMode ? this.mThemeIconManager.pickColorForSystem(bitmap) : false;
                        boolean pickColorForIcon = isInPickIconColorMode ? this.mThemeIconManager.pickColorForIcon(bitmap) : false;
                        VLog.d(TAG, "pickColorForThemeCustom, which = " + which + ", pickColorForSystem = " + pickColorForSystem + ", pickColorForIcon = " + pickColorForIcon + ", isInPickSystemColorMode = " + isInPickSystemColorMode + ", isInPickIconColorMode = " + isInPickIconColorMode);
                    }
                }
            } catch (Exception e) {
                VLog.e(TAG, "pickColorForThemeCustom error " + e);
            }
        } finally {
            Binder.restoreCallingIdentity(origId);
        }
    }

    public void showOceanWallpaperDialog(final View.OnClickListener listener, final Context context) {
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.2
            @Override // java.lang.Runnable
            public void run() {
                AlertDialog.Builder builder;
                Context tmpContext = context;
                try {
                    builder = new AlertDialog.Builder(tmpContext, 51314692);
                } catch (Exception e) {
                    tmpContext = context.getApplicationContext();
                    builder = new AlertDialog.Builder(tmpContext, 51314692);
                }
                View view = LayoutInflater.from(tmpContext).inflate(50528421, (ViewGroup) null);
                TextView message = (TextView) view.findViewById(51183888);
                WallpaperInfo wallpaperInfo = VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.getWallpaperInfo(VivoWallpaperManagerServiceImpl.this.mWallpaperManagerService.mCurrentUserId);
                CharSequence wallpaperName = "Ocean";
                if (wallpaperInfo != null) {
                    wallpaperName = wallpaperInfo.loadLabel(context.getPackageManager());
                }
                message.setText(context.getString(51249465, wallpaperName, wallpaperName));
                builder.setTitle(51249464);
                builder.setView(view);
                final AlertDialog dialog = builder.create();
                TextView agree = (TextView) view.findViewById(51183627);
                TextView cancel = (TextView) view.findViewById(51183681);
                agree.setOnClickListener(new View.OnClickListener() { // from class: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.2.1
                    @Override // android.view.View.OnClickListener
                    public void onClick(View v) {
                        dialog.dismiss();
                    }
                });
                cancel.setOnClickListener(new View.OnClickListener() { // from class: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.2.2
                    @Override // android.view.View.OnClickListener
                    public void onClick(View v) {
                        listener.onClick(v);
                        dialog.dismiss();
                    }
                });
                dialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
                dialog.getWindow().setGravity(80);
                dialog.getWindow().setBackgroundDrawableResource(R.color.transparent);
                dialog.show();
            }
        });
    }

    private void setDeviceFolded(boolean folded) {
        if (this.mFoldable != folded) {
            this.mFoldable = folded;
        }
    }

    public boolean getDeviceFoldedState() {
        return this.mFoldable;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:36:0x00b8  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void generateCropForFold(int r18, android.graphics.Bitmap r19, com.android.server.wallpaper.WallpaperData r20) {
        /*
            Method dump skipped, instructions count: 280
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wallpaper.VivoWallpaperManagerServiceImpl.generateCropForFold(int, android.graphics.Bitmap, com.android.server.wallpaper.WallpaperData):void");
    }

    private void setFoldScreenSecondarySize(Context context) {
        DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
        Display[] displays = displayManager.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
        if (displays != null) {
            for (Display display : displays) {
                if ("local:secondary".equals(display.getUniqueId())) {
                    DisplayInfo displayInfo = new DisplayInfo();
                    display.getDisplayInfo(displayInfo);
                    this.mFoldScreenSecondaryWidth = displayInfo.logicalWidth;
                    this.mFoldScreenSecondaryHeight = displayInfo.logicalHeight;
                }
            }
        }
    }

    public File getWallpaperWithFold(WallpaperData wallpaper) {
        File foldFile = new File(wallpaper.getCropFile().getAbsolutePath() + "_unfold");
        if (!foldFile.exists()) {
            return null;
        }
        return foldFile;
    }

    private Bitmap loadFromFile(String path, BitmapFactory.Options opts) {
        try {
            File f = new File(path);
            if (f.exists() && !f.isDirectory()) {
                Bitmap bm = BitmapFactory.decodeFile(path, opts);
                return bm;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public int getCropFlagByName(String name) {
        if (name == null || name.equals("")) {
            return -1;
        }
        int index = name.indexOf("cropflag");
        String num = name.substring(index + 8);
        if (num == null || name.equals("")) {
            return -1;
        }
        VSlog.w(TAG, "getCropFlagByName name =" + name + " , num =" + num);
        try {
            return Integer.valueOf(num).intValue();
        } catch (Exception e) {
            return -1;
        }
    }

    public boolean isFoldable() {
        if ("foldable".equals(FtDeviceInfo.getDeviceType())) {
            return true;
        }
        return false;
    }

    public void saveCropFileToCache(WallpaperData wallpaper) {
        if (wallpaper.name == null || wallpaper.name.equals("")) {
            return;
        }
        String name = wallpaper.name;
        int slash = name.lastIndexOf(47);
        if (slash > 0) {
            name = name.substring(slash + 1);
        }
        try {
            File cacheDir = new File(CROP_CACHE_DIR);
            if (!cacheDir.exists()) {
                cacheDir.mkdir();
                FileUtils.setPermissions(cacheDir.getPath(), 505, -1, -1);
            }
            File file = new File(cacheDir, name);
            boolean success = FileUtils.copyFile(getWallpaperWithFold(wallpaper), file);
            if (!success) {
                file.delete();
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public boolean isExistsForCropCachFile(WallpaperData wallpaper) {
        File file = getCropCachFile(wallpaper);
        if (file == null || !file.exists()) {
            return false;
        }
        return true;
    }

    public ParcelFileDescriptor getCropCachFileForFold(WallpaperData wallpaper) {
        File file = getCropCachFile(wallpaper);
        if (file == null || !file.exists()) {
            return null;
        }
        try {
            return ParcelFileDescriptor.open(file, 268435456);
        } catch (FileNotFoundException e) {
            VSlog.w(TAG, "Error getting cacheCropFile", e);
            return null;
        }
    }

    private File getCropCachFile(WallpaperData wallpaper) {
        if (wallpaper.name == null || wallpaper.name.equals("")) {
            return null;
        }
        String name = wallpaper.name;
        int slash = name.lastIndexOf(47);
        if (slash > 0) {
            name = name.substring(slash + 1);
        }
        File file = new File(CROP_CACHE_DIR, name);
        if (file.exists()) {
            return file;
        }
        return null;
    }

    private void deleteCachFileAndCropFile(WallpaperData wallpaper) {
        File cachFile = getCropCachFile(wallpaper);
        if (cachFile != null && cachFile.exists()) {
            cachFile.delete();
        }
        File cropFile = getWallpaperWithFold(wallpaper);
        if (cropFile != null && cropFile.exists()) {
            cropFile.delete();
        }
    }

    public int[] getFoldScreenSecondaryDisplay() {
        int[] displays = {-1, -1};
        if (this.mFoldScreenSecondaryHeight == -1 || this.mFoldScreenSecondaryWidth == -1) {
            setFoldScreenSecondarySize(this.mContext);
            if (this.mFoldScreenSecondaryHeight == -1 || this.mFoldScreenSecondaryWidth == -1) {
                return displays;
            }
        }
        displays[0] = this.mFoldScreenSecondaryHeight;
        displays[1] = this.mFoldScreenSecondaryWidth;
        return displays;
    }

    private String getWallpaperPackageName(WallpaperData wallpaper) {
        if (wallpaper != null && wallpaper.connection != null && wallpaper.connection.mInfo != null) {
            return wallpaper.connection.mInfo.getPackageName();
        }
        return null;
    }

    public static int getWhichForCompatic(int which) {
        return which & 1073741823;
    }

    public ParcelFileDescriptor getWallpaperForAuxiliaryDisplay(int userId, int which) throws FileNotFoundException {
        WallpaperData wallpaperData;
        WallpaperData wallpaper = this.mWallpaperManagerService.getWallpaperSafeLocked(getFolderUserId(userId), getWhichForCompatic(which));
        if (DEBUG) {
            VSlog.w(TAG, "getWallpaperForAuxiliaryDisplay  whick =" + which + " cropFileExist =" + wallpaper.getCropFile().exists());
        }
        if (!wallpaper.getCropFile().exists()) {
            if (getWhichForCompatic(which) == 2) {
                wallpaperData = (WallpaperData) this.mWallpaperManagerService.mLockWallpaperMap.get(userId);
            } else {
                wallpaperData = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(userId);
            }
            if (wallpaperData == null) {
                return null;
            }
            ParcelFileDescriptor cachePFD = getCropCachFileForFold(wallpaperData);
            if (cachePFD == null) {
                File foldFile = getWallpaperWithFold(wallpaperData);
                if (foldFile != null && foldFile.exists()) {
                    try {
                        return ParcelFileDescriptor.open(foldFile, 268435456);
                    } catch (FileNotFoundException e) {
                        VSlog.w(TAG, "Error getting cacheCropFile", e);
                    }
                }
                return null;
            }
            return cachePFD;
        }
        try {
            ParcelFileDescriptor pdfvivo = ParcelFileDescriptor.open(wallpaper.getCropFile(), 268435456);
            return pdfvivo;
        } catch (Exception e2) {
            VSlog.w(TAG, "Error setting wallpaper", e2);
            return null;
        }
    }

    public static int getFolderUserId(int userId) {
        return 1073741824 | userId;
    }

    public static int getUserId(int userId) {
        if (useMultiService()) {
            return (-1073741825) & userId;
        }
        return userId;
    }

    public static boolean useMultiService() {
        return "foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType());
    }

    public void writeWallpaperAttributesForMultiService(TypedXmlSerializer out, WallpaperData wallpaper) throws IllegalStateException, IOException, IllegalArgumentException {
        if (!useMultiService()) {
            return;
        }
        if (DEBUG) {
            VSlog.v(TAG, "writeWallpaperAttributesForMultiService: wallpaperComponent" + wallpaper.wallpaperComponent + " nextWallpaperComponent =" + wallpaper.nextWallpaperComponent + " auxiliaryComponent =" + wallpaper.secondWallpaperComponent + " lockComponent =" + wallpaper.lockWallpaperComponent + " auxiliaryLockComponent =" + wallpaper.secondLockWallpaperComponent + " caller =" + Debug.getCallers(7));
        }
        if (wallpaper.secondWallpaperComponent != null) {
            out.attribute((String) null, "auxiliaryComponent", wallpaper.secondWallpaperComponent.flattenToShortString());
        }
        if (wallpaper.lockWallpaperComponent != null) {
            out.attribute((String) null, "lockComponent", wallpaper.lockWallpaperComponent.flattenToShortString());
        }
        if (wallpaper.secondLockWallpaperComponent != null) {
            out.attribute((String) null, "auxiliaryLockComponent", wallpaper.secondLockWallpaperComponent.flattenToShortString());
        }
        out.attributeInt((String) null, "showFlags", wallpaper.mShowFlags);
    }

    public void loadSettingsLockedForMultiService(TypedXmlPullParser parser, WallpaperData wallpaper) {
        ComponentName componentNameUnflattenFromString;
        ComponentName componentNameUnflattenFromString2;
        ComponentName componentNameUnflattenFromString3;
        String auxiliaryComponent = parser.getAttributeValue((String) null, "auxiliaryComponent");
        if (auxiliaryComponent != null) {
            componentNameUnflattenFromString = ComponentName.unflattenFromString(auxiliaryComponent);
        } else {
            componentNameUnflattenFromString = null;
        }
        wallpaper.secondWallpaperComponent = componentNameUnflattenFromString;
        String lockComponent = parser.getAttributeValue((String) null, "lockComponent");
        if (lockComponent != null) {
            componentNameUnflattenFromString2 = ComponentName.unflattenFromString(lockComponent);
        } else {
            componentNameUnflattenFromString2 = null;
        }
        wallpaper.lockWallpaperComponent = componentNameUnflattenFromString2;
        String auxiliaryLockComponent = parser.getAttributeValue((String) null, "auxiliaryLockComponent");
        if (auxiliaryLockComponent != null) {
            componentNameUnflattenFromString3 = ComponentName.unflattenFromString(auxiliaryLockComponent);
        } else {
            componentNameUnflattenFromString3 = null;
        }
        wallpaper.secondLockWallpaperComponent = componentNameUnflattenFromString3;
        ComponentName oldImageWallpaper = ComponentName.unflattenFromString("com.android.systemui/.ImageWallpaper");
        if (oldImageWallpaper.equals(wallpaper.nextWallpaperComponent)) {
            wallpaper.nextWallpaperComponent = this.mWallpaperManagerService.mImageWallpaper;
        }
        if (oldImageWallpaper.equals(wallpaper.secondWallpaperComponent)) {
            wallpaper.secondWallpaperComponent = this.mWallpaperManagerService.mImageWallpaper;
        }
        if (oldImageWallpaper.equals(wallpaper.lockWallpaperComponent)) {
            wallpaper.lockWallpaperComponent = this.mWallpaperManagerService.mImageWallpaper;
        }
        if (oldImageWallpaper.equals(wallpaper.secondLockWallpaperComponent)) {
            wallpaper.secondLockWallpaperComponent = this.mWallpaperManagerService.mImageWallpaper;
        }
        wallpaper.mShowFlags = parser.getAttributeInt((String) null, "showFlags", 0);
    }

    public String getComponentNameForDisplay(int userId, int which) {
        String componentName = getComponentNameForDisplayCore(userId, which);
        if (componentName != null && this.mWallpaperManagerService.mImageWallpaper != null && componentName.equals(this.mWallpaperManagerService.mImageWallpaper.flattenToShortString())) {
            componentName = "com.android.systemui/.ImageWallpaper";
        }
        VSlog.v(TAG, "getComponentNameForDisplay userId =" + userId + " which =" + which + " componentName =" + (componentName != null ? componentName : "null"));
        return componentName;
    }

    public String getComponentNameForDisplayCore(int userId, int which) {
        int userId2 = ActivityManager.handleIncomingUser(Binder.getCallingPid(), Binder.getCallingUid(), userId, false, true, "getWallpaperInfo", null);
        WallpaperData mainWallpaper = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
        synchronized (this.mWallpaperManagerService.mLock) {
            if (which < 0) {
                if ((getWhichForCompatic(which) & 2) != 0) {
                    WallpaperData wallpaper = (WallpaperData) this.mWallpaperManagerService.mLockWallpaperMap.get(getFolderUserId(userId2));
                    if (wallpaper != null && wallpaper.connection != null && wallpaper.wallpaperComponent != null) {
                        return wallpaper.wallpaperComponent.flattenToShortString();
                    }
                    if (mainWallpaper != null && mainWallpaper.secondLockWallpaperComponent != null) {
                        return mainWallpaper.secondLockWallpaperComponent.flattenToShortString();
                    }
                    if (wallpaper != null && (wallpaper.mWhich & 2) != 0) {
                        return "ImageWallpaper";
                    }
                    if (wallpaper != null && (wallpaper.mWhich & 2) == 0 && this.mWallpaperManagerService.mDefaultWallpaperComponent == null && !wallpaper.getCropFile().exists()) {
                        return "ImageWallpaper";
                    }
                }
                if ((getWhichForCompatic(which) & 1) != 0) {
                    WallpaperData wallpaper2 = this.mWallpaperManagerService.getWallpaperSafeLocked(getFolderUserId(userId2), 1);
                    if (wallpaper2 != null && wallpaper2.connection != null && wallpaper2.wallpaperComponent != null) {
                        return wallpaper2.wallpaperComponent.flattenToShortString();
                    }
                    if (mainWallpaper != null && mainWallpaper.secondWallpaperComponent != null) {
                        return mainWallpaper.secondWallpaperComponent.flattenToShortString();
                    }
                }
            } else {
                if ((getWhichForCompatic(which) & 2) != 0) {
                    WallpaperData wallpaper3 = (WallpaperData) this.mWallpaperManagerService.mLockWallpaperMap.get(userId2);
                    if (wallpaper3 != null && wallpaper3.connection != null && wallpaper3.wallpaperComponent != null) {
                        return wallpaper3.wallpaperComponent.flattenToShortString();
                    }
                    if (mainWallpaper != null && mainWallpaper.lockWallpaperComponent != null) {
                        return mainWallpaper.lockWallpaperComponent.flattenToShortString();
                    }
                    if (wallpaper3 != null && (wallpaper3.mWhich & 2) != 0) {
                        return "ImageWallpaper";
                    }
                    if (wallpaper3 != null && (wallpaper3.mWhich & 2) == 0 && this.mWallpaperManagerService.mDefaultWallpaperComponent == null && !wallpaper3.getCropFile().exists()) {
                        return "ImageWallpaper";
                    }
                }
                if ((getWhichForCompatic(which) & 1) != 0) {
                    WallpaperData wallpaper4 = this.mWallpaperManagerService.getWallpaperSafeLocked(userId2, 1);
                    if (wallpaper4 != null && wallpaper4.connection != null && wallpaper4.wallpaperComponent != null) {
                        return wallpaper4.wallpaperComponent.flattenToShortString();
                    }
                    if (mainWallpaper != null && mainWallpaper.wallpaperComponent != null) {
                        return mainWallpaper.wallpaperComponent.flattenToShortString();
                    }
                }
            }
            return null;
        }
    }

    public void setWallpaperComponentForSpecialWallpaper(ComponentName name, int kind) {
        boolean isJingShen = (kind & 32) != 0;
        int kind2 = kind & (-33);
        WallpaperData wallpaper = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
        synchronized (this.mWallpaperManagerService.mLock) {
            this.mWallpaperManagerService.setWallpaperComponent(name, "", isJingShen ? 3 | 32 : 3, this.mWallpaperManagerService.mCurrentUserId);
            if (wallpaper != null && wallpaper.wallpaperComponent != null && wallpaper.wallpaperComponent.equals(name)) {
                wallpaper.wallpaperKinds = kind2;
            } else if (wallpaper != null) {
                wallpaper.wallpaperKinds = -1;
            }
        }
        VSlog.w(TAG, "setWallpaperComponentForSpecialWallpaper name =" + (name == null ? "" : name) + "wallpaperKinds =" + (wallpaper != null ? wallpaper.wallpaperKinds : -2) + " isJingShen =" + isJingShen + " Kind =" + kind2);
    }

    public int getWallpaperKind() {
        WallpaperData wallpaperData = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
        if (wallpaperData != null) {
            return wallpaperData.wallpaperKinds;
        }
        return -1;
    }

    public void resetWallpaperKind() {
        WallpaperData wallpaperData = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
        if (wallpaperData != null) {
            wallpaperData.wallpaperKinds = -1;
        }
    }

    public boolean isSystemAsLockWallpaper(boolean isOuter) {
        WallpaperData systemWallpaper;
        WallpaperData lockWallpaper;
        if (isOuter) {
            systemWallpaper = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(getFolderUserId(this.mWallpaperManagerService.mCurrentUserId));
            lockWallpaper = (WallpaperData) this.mWallpaperManagerService.mLockWallpaperMap.get(getFolderUserId(this.mWallpaperManagerService.mCurrentUserId));
            if ((getWhichForCompatic(systemWallpaper.mWhich) & 2) == 0 && (getWhichForCompatic(systemWallpaper.mWhich) & 1) == 0) {
                return isSystemAsLockWallpaper(false);
            }
        } else {
            systemWallpaper = (WallpaperData) this.mWallpaperManagerService.mWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
            lockWallpaper = (WallpaperData) this.mWallpaperManagerService.mLockWallpaperMap.get(this.mWallpaperManagerService.mCurrentUserId);
        }
        VSlog.w(TAG, "isSystemAsLockWallpaper systemWallpaper =" + (systemWallpaper == null ? "--null" : systemWallpaper) + " lockWallpaper =" + (lockWallpaper != null ? lockWallpaper : "--null") + " isOuter =" + isOuter + " whichPending =" + getWhichForCompatic(systemWallpaper.mWhich) + " lockWhich =" + (lockWallpaper != null ? getWhichForCompatic(lockWallpaper.mWhich) : -1) + " mCurrentUserId =" + this.mWallpaperManagerService.mCurrentUserId);
        return (lockWallpaper == null || lockWallpaper.getCropFile() == null || !lockWallpaper.getCropFile().exists()) && systemWallpaper != null && ((getWhichForCompatic(systemWallpaper.mWhich) & 2) != 0 || lockWallpaper == null || lockWallpaper.getCropFile() == null || !lockWallpaper.getCropFile().exists());
    }

    public void maybeDetachLastWallpapersForMultiService(WallpaperData newWallpaper) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.maybeDetachLastWallpapers(newWallpaper);
        }
    }

    public void updateCurrentWallpapersForMultiService(WallpaperData newWallpaper) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.updateCurrentWallpapers(newWallpaper, true);
        }
    }

    public void setMultiWallpaper(ComponentName name, int which, int userId, boolean isFromForegroundApp, boolean fromImageWallpaper, IRemoteCallback reply) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.setMultiWallpaper(name, which, userId, isFromForegroundApp, fromImageWallpaper, reply);
        }
    }

    public void switchUserForMultiService(WallpaperData wallpaper, IRemoteCallback reply) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.switchUserForMultiService(wallpaper, reply);
        }
    }

    public void setLastSystemWallpaperId(int wallpaperId) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.setLastSystemWallpaperId(wallpaperId);
        }
    }

    public void updateSpecialWallpaperForFold(boolean isOcean, ComponentName componentName) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.updateSpecialWallpaperForFold(isOcean, componentName);
        }
    }

    public void updateWallpaperDbInfo(boolean forceClear, int which, String callingPackage, String name, int userId) {
        if (!forceClear && (getWhichForCompatic(which) & 2) != 0) {
            if ((which & 32) == 32) {
                putIntForUser(which, "unlock_wallpaper_type", 32, userId);
            } else {
                putIntForUser(which, "unlock_wallpaper_type", 0, userId);
            }
        }
        if (forceClear) {
            putIntForUser(which, "unlock_wallpaper_type", 0, userId);
        }
    }

    public void putIntForUser(int which, String key, int value, int userId) {
        long origId = Binder.clearCallingIdentity();
        try {
            if (which < 0) {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "second_" + key, value, getUserId(userId));
            } else if (which <= 1073741824) {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "second_" + key, value, getUserId(userId));
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
            } else {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), key, value, userId);
            }
            Binder.restoreCallingIdentity(origId);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(origId);
            throw th;
        }
    }

    public void updateWallpaperResDbInfo(int which, String value, int userId) {
        if (this.mMultiWallpaperController != null) {
            this.mMultiWallpaperController.updateWallpaperResDbInfo(which, value, userId);
        }
    }
}
