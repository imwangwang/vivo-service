package com.android.server.am;

import android.app.ActivityManagerInternal;
import android.app.AppGlobals;
import android.app.AppOpsManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtFeature;
import com.android.server.IFreezeStateHelper;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.VivoSystemServiceFactory;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.security.client.IVivoPermissionCallback;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBroadcastQueueModernImpl implements IVivoBroadcastQueueModern {
    private static final String AUTHORITY = "com.vivo.permissionmanager.provider.permission";
    private static final int AUTOSTARTEVENT = 202;
    private static final String BROADCAST_ABORTED = "android.intent.action.BROADCAST_ABORTED";
    private static final String BROADCAST_ABORTED_INTENT = "BROADCAST_ABORTED_INTENT";
    private static final String BROADCAST_ABORTED_PACKAGENAME = "packageName";
    private static final String BROADCAST_ABORTED_PERMISSION = "android.permission.SET_ACTIVITY_WATCHER";
    private static final Uri CONTENT_URI;
    private static final String PKGNAME = "pkgname";
    static final String TAG = "VivoBroadcastQueueModernImpl";
    private static final boolean isAutoStartSupport;
    private static final boolean isVos;
    private BgAppForbidDBObserver mBgAppForbidDBObserver;
    public Context mContext;
    private FileReader mFileReader;
    private BufferedReader mFileReaderBuffer;
    private BufferedWriter mFileWriteBuffer;
    private FileWriter mFilewriter;
    ActivityManagerService mService;
    private VivoFirewall mVivoFirewall;
    private IFreezeStateHelper mVivoFreezeState;
    private ArrayList<String> savedWhiteListAppsName;
    private static VivoBroadcastQueueModernImpl INSTANCE = null;
    private static ArrayList<String> mForbidAppsName = new ArrayList<>();
    private static boolean mIsQuerying = false;
    private static final ArrayMap<String, ArrayList<String>> UNFILTER_ACTION_MAP = new ArrayMap<>();
    private BroadcastQueueModernImpl mBroadcastQueueModern = null;
    final int MSG_QUERY_DB = AUTOSTARTEVENT;
    private final String QUERY_SELECTION = "currentstate=1";
    private final String dataDir = "/data/";
    private final String dataBbkCoreDir = "/data/bbkcore/";
    private final String FORBID_BGAPPS_LIST_NAMES = "forbidBgStartAppsName.txt";
    AbsVivoVgcManager mVivoVgcManager = null;
    List<String> mBlackListVgc = new ArrayList();
    private final String KEY_AUTOSTART_BLACKLIST = "autostart_blacklist";
    private final boolean isInFactoryMode = "yes".equals(SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    int mHangPendingBroadcastRecvIndex = -1;
    private ArrayList<String> mBroadcastWhiteList = null;
    private final String CONTROL_WHITELIST = "install_broadcast_control_white_list";

    static {
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_DISABLED", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_UPDATE_OPTIONS", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_UPDATE", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_ENABLED", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_DELETED", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_CONFIGURE", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_BIND", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.appwidget.action.APPWIDGET_PICK", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.intent.action.HEADSET_PLUG", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.intent.action.ANALOG_AUDIO_DOCK_PLUG", new ArrayList<>(Arrays.asList(VivoPermissionUtils.OS_PKG)));
        UNFILTER_ACTION_MAP.put("android.intent.action.MEDIA_BUTTON", new ArrayList<>(Arrays.asList("unknown")));
        UNFILTER_ACTION_MAP.put("vivo.intent.action.PRELOAD_VIVOCAM", new ArrayList<>(Arrays.asList("com.vivo.abe", "com.vivo.sps")));
        if ("TW".equals(SystemProperties.get("ro.product.customize.bbk", ""))) {
            UNFILTER_ACTION_MAP.put("com.google.android.c2dm.intent.RECEIVE", new ArrayList<>(Arrays.asList("com.google.android.gms")));
            UNFILTER_ACTION_MAP.put("com.google.firebase.MESSAGING_EVENT", new ArrayList<>(Arrays.asList("unknown")));
        }
        CONTENT_URI = Uri.parse("content://com.vivo.permissionmanager.provider.permission/bg_start_up_apps");
        isVos = "vos".equals(FtBuild.getOsName());
        isAutoStartSupport = FtFeature.isFeatureSupport("vivo.software.appautostartcontrol");
    }

    public static synchronized VivoBroadcastQueueModernImpl getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new VivoBroadcastQueueModernImpl();
        }
        return INSTANCE;
    }

    public VivoBroadcastQueueModernImpl() {
        this.mVivoFreezeState = null;
        VivoSystemServiceFactory vivoSystemServiceFactory = VivoSystemServiceFactory.getSystemServiceFactoryImpl();
        if (vivoSystemServiceFactory != null) {
            this.mVivoFreezeState = vivoSystemServiceFactory.createVivoFreezeStateHelper();
        }
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public void init(BroadcastQueueModernImpl broadcastQueueModern, ActivityManagerService service) {
        if (broadcastQueueModern == null || service == null) {
            VSlog.i(TAG, "container is " + broadcastQueueModern);
        }
        this.mBroadcastQueueModern = broadcastQueueModern;
        this.mService = service;
        this.mVivoFirewall = VivoFirewall.getInstance(this.mService.mContext);
    }

    public boolean isKeepFrozenBroadcast(Object bro, ProcessRecord app, boolean forceUnfreeze, String reason) {
        if (this.mVivoFreezeState != null) {
            return this.mVivoFreezeState.isKeepFrozenBroadcast(bro, app, forceUnfreeze, reason);
        }
        return false;
    }

    public boolean unFrozenByBroadcast(Object bro, ProcessRecord app, String reason) {
        if (this.mVivoFreezeState != null) {
            return this.mVivoFreezeState.unFrozenByBroadcast(bro, app, reason);
        }
        return false;
    }

    public void onFrozenPackage(boolean frozen, int uid) {
        if (this.mBroadcastQueueModern != null) {
            this.mBroadcastQueueModern.onFrozenPackage(frozen, uid);
        }
    }

    public void handleAbortBroadcast(Boolean resultAbort, final Intent brocastIntent, final String packageName) {
        if (resultAbort.booleanValue() && (brocastIntent.getFlags() & Dataspace.RANGE_FULL) == 0) {
            this.mService.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoBroadcastQueueModernImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    Bundle bundle = new Bundle();
                    bundle.putObject(VivoBroadcastQueueModernImpl.BROADCAST_ABORTED_INTENT, brocastIntent);
                    Intent intent = new Intent(VivoBroadcastQueueModernImpl.BROADCAST_ABORTED);
                    intent.putExtra("packageName", packageName);
                    intent.putExtras(bundle);
                    intent.addFlags(1073741824);
                    VivoBroadcastQueueModernImpl.this.mService.mContext.sendBroadcastAsUser(intent, UserHandle.ALL, VivoBroadcastQueueModernImpl.BROADCAST_ABORTED_PERMISSION);
                }
            });
        }
    }

    public void startObserveForbidDB() {
        if (this.mBgAppForbidDBObserver == null) {
            this.mBgAppForbidDBObserver = new BgAppForbidDBObserver(UnifiedConfigThread.getHandler());
            this.mBgAppForbidDBObserver.observe();
        }
        if (ActivityManagerDebugConfig.DEBUG_BROADCAST) {
            VSlog.v(TAG, " calling getForbidBgStartAppsName method ! ");
        }
        mForbidAppsName = getForbidBgStartAppsName("forbidBgStartAppsName.txt");
    }

    private boolean isFileExist(String fileName) {
        File file = new File(fileName);
        if (file.exists() && file.isFile()) {
            return true;
        }
        return false;
    }

    public void systemReady() {
        if (!isFileExist("/data/bbkcore/forbidBgStartAppsName.txt")) {
            UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.VivoBroadcastQueueModernImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$systemReady$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:16:0x0049 A[PHI: r1
      0x0049: PHI (r1v4 'cursor' android.database.Cursor) = (r1v3 'cursor' android.database.Cursor), (r1v6 'cursor' android.database.Cursor) binds: [B:24:0x0059, B:15:0x0047] A[DONT_GENERATE, DONT_INLINE]] */
    /* JADX WARN: Removed duplicated region for block: B:28:0x0063  */
    /* JADX WARN: Removed duplicated region for block: B:37:0x007e  */
    /* renamed from: queryFromForbidBgStartUpList, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$systemReady$0() throws java.lang.Throwable {
        /*
            r9 = this;
            r0 = 0
            r1 = 0
            com.android.server.am.BroadcastQueueModernImpl r2 = r9.mBroadcastQueueModern     // Catch: java.lang.Throwable -> L4f java.lang.Exception -> L53
            com.android.server.am.ActivityManagerService r2 = r2.mService     // Catch: java.lang.Throwable -> L4f java.lang.Exception -> L53
            android.content.Context r2 = r2.mContext     // Catch: java.lang.Throwable -> L4f java.lang.Exception -> L53
            android.content.ContentResolver r3 = r2.getContentResolver()     // Catch: java.lang.Throwable -> L4f java.lang.Exception -> L53
            android.net.Uri r4 = com.android.server.am.VivoBroadcastQueueModernImpl.CONTENT_URI     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            java.lang.String r0 = "pkgname"
            java.lang.String[] r5 = new java.lang.String[]{r0}     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            java.lang.String r6 = "currentstate=1"
            r7 = 0
            r8 = 0
            android.database.Cursor r0 = r3.query(r4, r5, r6, r7, r8)     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            r1 = r0
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            if (r0 == 0) goto L28
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            r0.clear()     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
        L28:
            if (r1 == 0) goto L47
        L2a:
            boolean r0 = r1.moveToNext()     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            if (r0 == 0) goto L47
            r0 = 0
            java.lang.String r0 = r1.getString(r0)     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            java.util.ArrayList<java.lang.String> r2 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            if (r2 != 0) goto L40
            java.util.ArrayList r2 = new java.util.ArrayList     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            r2.<init>()     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName = r2     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
        L40:
            java.util.ArrayList<java.lang.String> r2 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            r2.add(r0)     // Catch: java.lang.Exception -> L4d java.lang.Throwable -> L7b
            goto L2a
        L47:
            if (r1 == 0) goto L5c
        L49:
            r1.close()
            goto L5c
        L4d:
            r0 = move-exception
            goto L56
        L4f:
            r2 = move-exception
            r3 = r0
            r0 = r2
            goto L7c
        L53:
            r2 = move-exception
            r3 = r0
            r0 = r2
        L56:
            r0.printStackTrace()     // Catch: java.lang.Throwable -> L7b
            if (r1 == 0) goto L5c
            goto L49
        L5c:
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName
            java.lang.String r2 = "forbidBgStartAppsName.txt"
            if (r0 == 0) goto L68
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName
            r9.saveForbidBgStartAppsName(r0, r2)
        L68:
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName
            if (r0 == 0) goto L74
            java.util.ArrayList<java.lang.String> r0 = com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName
            int r0 = r0.size()
            if (r0 != 0) goto L7a
        L74:
            java.util.ArrayList r0 = r9.getForbidBgStartAppsName(r2)
            com.android.server.am.VivoBroadcastQueueModernImpl.mForbidAppsName = r0
        L7a:
            return
        L7b:
            r0 = move-exception
        L7c:
            if (r1 == 0) goto L81
            r1.close()
        L81:
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoBroadcastQueueModernImpl.lambda$systemReady$0():void");
    }

    class BgAppForbidDBObserver extends ContentObserver {
        public BgAppForbidDBObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            VSlog.i(VivoBroadcastQueueModernImpl.TAG, "calling observe method ! ");
            ContentResolver resolver = VivoBroadcastQueueModernImpl.this.mBroadcastQueueModern.mService.mContext.getContentResolver();
            resolver.registerContentObserver(VivoBroadcastQueueModernImpl.CONTENT_URI, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) throws Throwable {
            VSlog.i(VivoBroadcastQueueModernImpl.TAG, "calling onChange method !");
            VivoBroadcastQueueModernImpl.this.lambda$systemReady$0();
        }
    }

    public void saveForbidBgStartAppsName(ArrayList<String> whiteList, String fileName) throws IOException {
        try {
            File file = new File("/data/bbkcore/" + fileName);
            if (file.exists() && file.isFile()) {
                file.delete();
            }
            if (whiteList == null || whiteList.size() == 0) {
                return;
            }
            try {
                file.createNewFile();
            } catch (Exception e) {
                VSlog.w(TAG, "createNewFile error " + e.getMessage());
            }
            this.mFilewriter = new FileWriter(file);
            this.mFileWriteBuffer = new BufferedWriter(this.mFilewriter);
            Iterator<String> it = whiteList.iterator();
            while (it.hasNext()) {
                String appName = it.next();
                this.mFileWriteBuffer.write(appName);
                this.mFileWriteBuffer.newLine();
            }
            this.mFileWriteBuffer.close();
            this.mFilewriter.close();
        } catch (Exception e2) {
            VSlog.i(TAG, "exception is : " + e2.getMessage());
        }
    }

    public ArrayList<String> getForbidBgStartAppsName(String fileName) throws IOException {
        this.savedWhiteListAppsName = new ArrayList<>();
        try {
            File file = new File("/data/bbkcore/" + fileName);
            if (!file.exists()) {
                return this.savedWhiteListAppsName;
            }
            this.mFileReader = new FileReader(file);
            this.mFileReaderBuffer = new BufferedReader(this.mFileReader);
            String appName = this.mFileReaderBuffer.readLine();
            while (appName != null) {
                this.savedWhiteListAppsName.add(appName);
                appName = this.mFileReaderBuffer.readLine();
            }
            this.mFileReaderBuffer.close();
            this.mFileReader.close();
            return this.savedWhiteListAppsName;
        } catch (Exception e) {
            VSlog.i(TAG, "exception is : " + e.getMessage() + " ! ! ");
            return this.savedWhiteListAppsName;
        }
    }

    public boolean filterBroadcastIfNeed(BroadcastRecord r, ResolveInfo info) throws PackageManager.NameNotFoundException {
        boolean toBeFiltered;
        String defaultInput;
        boolean toBeFiltered2;
        if (!isAutoStartSupport) {
            VSlog.w(TAG, "AutoStart is not supported!");
            return false;
        }
        if (!SystemProperties.get("ro.cmcc.test", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals(LcmProperty.DEFAULT_SYS_LOG_CTRL)) {
            return false;
        }
        boolean autoStartRecord = true;
        boolean isInAppList = mForbidAppsName != null && mForbidAppsName.contains(info.activityInfo.applicationInfo.packageName);
        if (!isInAppList) {
            toBeFiltered = false;
        } else {
            boolean toBeFiltered3 = true;
            if ((info.activityInfo.applicationInfo.flags & 1) != 0) {
                toBeFiltered3 = false;
            }
            String packageName = info.activityInfo.applicationInfo.packageName;
            if (toBeFiltered3 && this.mVivoFirewall.mWidgetAppController.allowMainAppSendToWidget(packageName, r.callerPackage)) {
                VSlog.i(TAG, "allow cpkg:" + r.callerPackage + " send br to" + packageName);
                return false;
            }
            String action = r.intent.getAction();
            ArrayList<String> senderPkgList = UNFILTER_ACTION_MAP.get(action);
            int receiverUserId = UserHandle.getUserId(info.activityInfo.applicationInfo.uid);
            int currentUserId = this.mService.mUserController.getCurrentUserId();
            if (receiverUserId != currentUserId && receiverUserId != 999) {
                VSlog.i(TAG, "toBefiltered is false, sender or receiver is not the same user");
                autoStartRecord = false;
                toBeFiltered = false;
            } else if (senderPkgList != null && (senderPkgList.contains(r.callerPackage) || senderPkgList.contains("unknown"))) {
                if (senderPkgList.contains("unknown")) {
                    if (((ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class)).tempAllowBroadcast(action)) {
                        toBeFiltered3 = false;
                        ((ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class)).removeFromTempAllowBroadcast(action);
                        VSlog.i(TAG, "toBefiltered is false, temp allow action = " + action);
                    }
                } else {
                    toBeFiltered3 = false;
                    VSlog.i(TAG, "toBefiltered is false, action = " + action);
                }
                autoStartRecord = false;
                toBeFiltered = toBeFiltered3;
            } else if (r.callingUid == info.activityInfo.applicationInfo.uid) {
                autoStartRecord = false;
                VSlog.i(TAG, "toBefiltered is false, app.uid equals r.callingUid is " + r.callingUid);
                if (r.callerApp == null && (info.activityInfo.applicationInfo.flags & 1) == 0 && this.mService.mProcessList.getUidProcStateLOSP(r.callingUid) == 20) {
                    VSlog.i(TAG, "==/==> B=1, app.processName " + info.activityInfo.applicationInfo.processName);
                    toBeFiltered = true;
                } else {
                    toBeFiltered = false;
                }
                if (toBeFiltered) {
                    try {
                        if (!r.intent.getIsVivoWidget()) {
                            toBeFiltered2 = toBeFiltered;
                        } else {
                            VSlog.w(TAG, "ignore widget action");
                            toBeFiltered2 = false;
                        }
                        toBeFiltered = toBeFiltered2;
                    } catch (Exception e) {
                        toBeFiltered = false;
                        VSlog.w(TAG, "Exception!");
                    }
                }
            } else {
                ResolveInfo ri = this.mBroadcastQueueModern.mService.mMMSResolveInfo;
                if (ri != null && ri.activityInfo.packageName.equals(info.activityInfo.applicationInfo.packageName)) {
                    VSlog.i(TAG, "Do not filtered : " + ri.activityInfo.packageName + " is a default Message app.");
                    autoStartRecord = false;
                    toBeFiltered = false;
                } else {
                    toBeFiltered = toBeFiltered3;
                }
            }
        }
        try {
            PackageInfo pi = this.mBroadcastQueueModern.mService.mContext.getPackageManager().getPackageInfo(info.activityInfo.applicationInfo.packageName, 0);
            if (pi != null && !info.activityInfo.applicationInfo.sourceDir.equals(pi.applicationInfo.sourceDir)) {
                VSlog.d(TAG, "exception! origin dir :" + info.activityInfo.applicationInfo.sourceDir + " change to " + pi.applicationInfo.sourceDir);
                autoStartRecord = false;
                toBeFiltered = true;
            }
        } catch (Exception e2) {
        }
        if (this.mBroadcastQueueModern.mService.getPackageManagerInternal().isPackageDataProtected(r.userId, info.activityInfo.applicationInfo.packageName)) {
            toBeFiltered = false;
            autoStartRecord = false;
        }
        try {
            if ((info.activityInfo.applicationInfo.flags & 1) == 0 && (info.activityInfo.applicationInfo.flags & 128) == 0 && info.activityInfo.applicationInfo.uid > 10000 && autoStartRecord && AppGlobals.getPackageManager().checkUidSignatures(info.activityInfo.applicationInfo.uid, 1000) != 0) {
                int filtered = toBeFiltered ? 1 : 0;
                VSlog.d(TAG, "intent:" + r.intent + ",toBeFiltered:" + toBeFiltered + ",userid:" + info.activityInfo.applicationInfo.uid + ",packageName:" + info.activityInfo.applicationInfo.packageName);
                VivoPermissionManager.getInstance().notePermissionRecord(info.activityInfo.applicationInfo.uid, info.activityInfo.applicationInfo.packageName, filtered, AUTOSTARTEVENT);
            }
        } catch (RemoteException e3) {
            VSlog.w(TAG, "filterBroadcastIfNeed checkUidSignatures error");
        }
        if ("com.google.android.c2dm.intent.RECEIVE".equals(r.intent.getAction()) && "1".equals(SystemProperties.get("persist.vivo.custom.phonelock"))) {
            toBeFiltered = true;
            if (ActivityManagerDebugConfig.DEBUG_BROADCAST) {
                VSlog.d(TAG, "filter google c2dm broadcast when phonelock");
            }
        }
        if (this.isInFactoryMode && this.mBlackListVgc != null) {
            String pkg = info.activityInfo.applicationInfo.packageName;
            if (this.mBlackListVgc.contains(info.activityInfo.applicationInfo.packageName)) {
                VSlog.i(TAG, "==/==> B=2, package name is " + pkg);
                toBeFiltered = true;
            }
        }
        if (!toBeFiltered && InputMethodScene.PKG_BAIDU_VIVO.equals(info.activityInfo.applicationInfo.packageName) && (("android.intent.action.BOOT_COMPLETED".equals(r.intent.getAction()) || "android.intent.action.LOCKED_BOOT_COMPLETED".equals(r.intent.getAction())) && (defaultInput = Settings.Secure.getString(this.mBroadcastQueueModern.mService.mContext.getContentResolver(), "default_input_method")) != null && !defaultInput.contains(InputMethodScene.PKG_BAIDU_VIVO))) {
            VSlog.d(TAG, "Forbid baidu_input_method for broadcast" + r.intent);
            toBeFiltered = true;
        }
        if (toBeFiltered) {
            VSlog.w(TAG, "==/==> " + info.activityInfo.applicationInfo.packageName + "/" + info.activityInfo.applicationInfo.uid + " for broadcast " + r.intent + ": XXXX");
        }
        return toBeFiltered;
    }

    private final class RequiredPermissionCallback extends IVivoPermissionCallback.Stub {
        private BroadcastRecord mCheckBR;
        private Object mCheckReceiver;
        private String mPackageName;

        public RequiredPermissionCallback(BroadcastRecord r, Object receiver, String packageName) {
            this.mCheckBR = null;
            this.mCheckReceiver = null;
            this.mPackageName = null;
            this.mCheckBR = r.maybeStripForHistory();
            this.mCheckReceiver = receiver;
            this.mPackageName = packageName;
        }

        public void onPermissionConfirmed(boolean result) throws RemoteException {
            if (result && this.mCheckBR != null && (this.mCheckReceiver instanceof BroadcastFilter) && this.mPackageName != null) {
                VSlog.d(VivoBroadcastQueueModernImpl.TAG, "onPermissionConfirmed, broadcast record: " + this.mCheckBR + ", receiver: " + this.mCheckReceiver + ", packageName: " + this.mPackageName);
                VivoBroadcastQueueModernImpl.this.mService.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoBroadcastQueueModernImpl.RequiredPermissionCallback.1
                    @Override // java.lang.Runnable
                    public void run() {
                        Intent intent = RequiredPermissionCallback.this.mCheckBR.intent;
                        intent.setPackage(RequiredPermissionCallback.this.mPackageName);
                        VivoBroadcastQueueModernImpl.this.mService.mContext.sendOrderedBroadcast(intent, -1, RequiredPermissionCallback.this.mCheckBR.requiredPermissions[0], AppOpsManager.opToPublicName(RequiredPermissionCallback.this.mCheckBR.appOp), null, null, null, null, RequiredPermissionCallback.this.mCheckBR.options.toBundle());
                    }
                });
            }
        }
    }

    public boolean checkVivoPermissionLocked(BroadcastRecord r, Object receiver, boolean ordered, int recIdx) {
        int uid;
        if (r == null || r.requiredPermissions == null || r.requiredPermissions.length == 0 || receiver == null || recIdx < 0) {
            return true;
        }
        String checkPermission = "";
        boolean needCheck = false;
        for (int i = 0; i < r.requiredPermissions.length; i++) {
            checkPermission = r.requiredPermissions[i];
            if ("android.permission.PROCESS_OUTGOING_CALLS".equals(checkPermission) || "android.permission.RECEIVE_SMS".equals(checkPermission) || "android.permission.RECEIVE_MMS".equals(checkPermission) || "android.permission.RECEIVE_WAP_PUSH".equals(checkPermission)) {
                needCheck = true;
                break;
            }
        }
        if (!needCheck) {
            return true;
        }
        if (ordered && this.mHangPendingBroadcastRecvIndex == recIdx) {
            VSlog.d(TAG, "It's mHangPendingBroadcast and already checked, GRANTED!");
            this.mHangPendingBroadcastRecvIndex = -1;
            return true;
        }
        String permission = checkPermission;
        int pid = 0;
        if (receiver instanceof BroadcastFilter) {
            BroadcastFilter filter = (BroadcastFilter) receiver;
            if (ordered) {
                this.mHangPendingBroadcastRecvIndex = recIdx;
            }
            pid = filter.receiverList.pid;
            uid = filter.receiverList.uid;
        } else if (receiver instanceof ResolveInfo) {
            ResolveInfo info = (ResolveInfo) receiver;
            this.mHangPendingBroadcastRecvIndex = recIdx;
            uid = info.activityInfo.applicationInfo.uid;
        } else {
            VSlog.e(TAG, "fatal error:Bad receiver!!!");
            return true;
        }
        int result = VivoPermissionManager.checkVivoPermissionWithCB(permission, pid, uid, new RequiredPermissionCallback(r, receiver, BroadcastRecord.getReceiverPackageName(receiver)));
        if (result == 3) {
            r.dispatchTime = 0L;
            r.dispatchClockTime = 0L;
        } else {
            this.mHangPendingBroadcastRecvIndex = -1;
        }
        return result == 1;
    }

    private void initBroadcastWhiteList(Context context) {
        if (this.mBroadcastWhiteList == null) {
            this.mBroadcastWhiteList = new ArrayList<>();
            final ContentResolver resolver = context.getContentResolver();
            updateBroadCastWhiteList(resolver);
            resolver.registerContentObserver(Settings.Secure.getUriFor("install_broadcast_control_white_list"), false, new ContentObserver(UnifiedConfigThread.getHandler()) { // from class: com.android.server.am.VivoBroadcastQueueModernImpl.2
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    VivoBroadcastQueueModernImpl.this.updateBroadCastWhiteList(resolver);
                }
            }, -1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBroadCastWhiteList(ContentResolver resolver) {
        this.mBroadcastWhiteList.clear();
        String whiteListString = Settings.Secure.getString(resolver, "install_broadcast_control_white_list");
        if (!TextUtils.isEmpty(whiteListString)) {
            this.mBroadcastWhiteList.addAll(Arrays.asList(whiteListString.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)));
        }
        VSlog.d(TAG, "brc white:" + whiteListString);
    }

    public boolean shouldSkipForVInstaller(BroadcastRecord r, ProcessRecord app, Object receiver) {
        ApplicationInfo info = null;
        if (app != null) {
            info = app.info;
        } else if (receiver instanceof ResolveInfo) {
            info = ((ResolveInfo) receiver).activityInfo.applicationInfo;
        }
        if (r.intent == null || info == null) {
            return false;
        }
        String action = r.intent.getAction();
        if ("android.intent.action.PACKAGE_ADDED".equals(action)) {
            initBroadcastWhiteList(this.mService.mContext);
            if (r.intent.getBooleanExtra("control_added_bro", false) && !info.isSystemApp() && !info.isSignedWithPlatformKey() && !this.mBroadcastWhiteList.contains(info.packageName)) {
                VSlog.d(TAG, "skip p_add to :" + info.packageName);
                return true;
            }
        }
        return false;
    }
}
