package com.vivo.services.backup;

import android.app.ActivityManager;
import android.app.IBackupAgent;
import android.app.backup.BackupManager;
import android.app.backup.IFullBackupRestoreObserver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.SparseArray;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.backup.BackupManagerService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.backup.util.VivoBackupReflectUtil;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import vivo.app.backup.IPackageBackupRestoreObserver;
import vivo.app.backup.IVivoBackupManager;
import vivo.app.backup.utils.DoubleInstanceUtil;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBackupManagerService extends IVivoBackupManager.Stub {
    private static final boolean DEBUG = false;
    public static final int FILE_FILTER_FLAG_ANDROID_DATA = 1;
    public static final int FILE_FILTER_FLAG_DATA_DATA = 2;
    public static final int FILE_FILTER_FLAG_NONE = 0;
    public static final int SINGLE_USER_TYPE_DEFAULT = 0;
    public static final int SINGLE_USER_TYPE_DUAL = 2;
    public static final int SINGLE_USER_TYPE_MAIN = 1;
    public static final String TAG = "VivoBackupManagerService";
    private Context mContext;
    private PowerManager mPowerManager;
    private PowerManager.WakeLock mWakelock;
    public static int SUPPORT_FULL_BACKUP = 1;
    public static int SUPPORT_BACKUP_ZIP = 2;
    public static int SUPPORT_RESTORE_EXTERNAL_ZIP = 3;
    public static int SUPPORT_BACKUP_IGNORE_APP_BACKUP_AGENT = 4;
    public static int SUPPORT_BACKUP_ZIP_EXPAND_EXTERNAL = 5;
    public static int SUPPORT_BACKUP_CUSTOMIZE_BACKUP = 6;
    public static int SUPPORT_BACKUP_SEPARATE = 7;
    public static int SUPPORT_SKIP_CLEAR_PACKAGE = 8;
    public static int SUPPORT_PARALLEL_BACKUP_RESTORE = 9;
    public static int SUPPORT_REGEX_FILTER_PATH = 10;
    public static int SUPPORT_FILTER_FULLBACKUP_SEPARATE = 11;
    public static int ERROR_COMMON = 1;
    public static int ERROR_NOT_SUPPORT = 2;
    public static int ERROR_TIMEOUT = 3;
    public static int ERROR_WAIT_PROCESS = 4;
    private static long WAIT_AGENT_BACKUP = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
    private static long WAIT_AGENT_RESTORE = 10000;
    private static String KEY_EXCLUDE_DATA_DATA_BACKUP_DIR = "EXCLUDE_DATA_DATA_BACKUP_DIR";
    private static String KEY_EXCLUDE_ANDORID_DATA_BACKUP_DIR = "EXCLUDE_ANDORID_DATA_BACKUP_DIR";
    private static String KEY_EXCLUDE_DATA_DATA_RESTORE_DIR = "EXCLUDE_DATA_DATA_RESTORE_DIR";
    private static String KEY_EXCLUDE_ANDORID_DATA_RESTORE_DIR = "EXCLUDE_ANDORID_DATA_RESTORE_DIR";
    public static HashSet<Integer> BACKUP_SUPPORT_FEATURE = new HashSet<Integer>() { // from class: com.vivo.services.backup.VivoBackupManagerService.1
        {
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_BACKUP_ZIP));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_FULL_BACKUP));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_RESTORE_EXTERNAL_ZIP));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_BACKUP_IGNORE_APP_BACKUP_AGENT));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_BACKUP_ZIP_EXPAND_EXTERNAL));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_BACKUP_CUSTOMIZE_BACKUP));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_BACKUP_SEPARATE));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_SKIP_CLEAR_PACKAGE));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_PARALLEL_BACKUP_RESTORE));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_REGEX_FILTER_PATH));
            add(Integer.valueOf(VivoBackupManagerService.SUPPORT_FILTER_FULLBACKUP_SEPARATE));
        }
    };
    final Random mTokenGenerator = new Random();
    final AtomicInteger mNextToken = new AtomicInteger();
    private final ConcurrentHashMap<Object, Integer> mFdMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Object, Boolean> mDualUserMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Object, Integer> mSingleUserMap = new ConcurrentHashMap<>();
    private final CopyOnWriteArraySet<String> mClearedPackages = new CopyOnWriteArraySet<>();
    private boolean mDirFullBackupEnable = false;
    private final CopyOnWriteArraySet<String> mFullBackupEnableMap = new CopyOnWriteArraySet<>();
    private Map<String, List<String>> mCustomizeBackupDirMap = new HashMap();
    private Map<String, List<String>> mCustomizeRestoreDirMap = new HashMap();
    private final Map<String, Map<String, List<String>>> mCustomizePackageBackupDirMap = new ConcurrentHashMap();
    private final Map<String, Map<String, List<String>>> mCustomizePackageRestoreDirMap = new ConcurrentHashMap();
    private final Map<String, List<String>> mPackageDataDataExcludeDir = new ConcurrentHashMap();
    private final Map<String, List<String>> mPackageAndroidDataExcludeDir = new ConcurrentHashMap();
    private final Map<String, List<String>> mPackageDataDataRestoreIgnoreDir = new ConcurrentHashMap();
    private final Map<String, List<String>> mPackageAndroidDataRestoreIgnoreDir = new ConcurrentHashMap();
    private boolean mEnableSkipWaitSp = false;
    private boolean mParallelBackupEnable = false;
    private int mFileFilterFlag = 3;
    private SparseArray<BackupRestoreParams> mParmslist = new SparseArray<>();

    public VivoBackupManagerService(Context context) {
        this.mContext = context;
        this.mPowerManager = (PowerManager) context.getSystemService("power");
        this.mWakelock = this.mPowerManager.newWakeLock(1, "*vivo backup*");
    }

    public boolean checkSupportFeature(int feature) {
        return BACKUP_SUPPORT_FEATURE.contains(Integer.valueOf(feature)) && BackupManager.IS_SUPPORT_VIVO_BACKUP_FEATURE;
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:101:0x0291
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Removed duplicated region for block: B:103:0x0294  */
    /* JADX WARN: Removed duplicated region for block: B:53:0x0161  */
    /* JADX WARN: Removed duplicated region for block: B:82:0x0205  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean backupPackage(java.lang.String r20, android.os.ParcelFileDescriptor r21, vivo.app.backup.IPackageBackupRestoreObserver r22, boolean r23, boolean r24, boolean r25, boolean r26, boolean r27, boolean r28, boolean r29, boolean r30) throws android.os.RemoteException {
        /*
            Method dump skipped, instructions count: 841
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.backupPackage(java.lang.String, android.os.ParcelFileDescriptor, vivo.app.backup.IPackageBackupRestoreObserver, boolean, boolean, boolean, boolean, boolean, boolean, boolean, boolean):boolean");
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:52:0x0147  */
    /* JADX WARN: Removed duplicated region for block: B:75:0x01e3  */
    /* JADX WARN: Removed duplicated region for block: B:95:0x0273  */
    /* JADX WARN: Type inference failed for: r0v22, types: [boolean] */
    /* JADX WARN: Type inference failed for: r0v28, types: [java.util.Map, java.util.Map<java.lang.String, java.util.Map<java.lang.String, java.util.List<java.lang.String>>>] */
    /* JADX WARN: Type inference failed for: r0v51, types: [boolean] */
    /* JADX WARN: Type inference failed for: r0v57, types: [java.util.Map, java.util.Map<java.lang.String, java.util.Map<java.lang.String, java.util.List<java.lang.String>>>] */
    /* JADX WARN: Type inference failed for: r3v13, types: [boolean] */
    /* JADX WARN: Type inference failed for: r7v22, types: [java.lang.StringBuilder] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean restoreBackupFile(java.lang.String r11, android.os.ParcelFileDescriptor r12, java.lang.String[] r13, vivo.app.backup.IPackageBackupRestoreObserver r14) throws android.os.RemoteException {
        /*
            Method dump skipped, instructions count: 802
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.restoreBackupFile(java.lang.String, android.os.ParcelFileDescriptor, java.lang.String[], vivo.app.backup.IPackageBackupRestoreObserver):boolean");
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:610:0x0f46
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Finally extract failed */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:168:0x03ed  */
    /* JADX WARN: Removed duplicated region for block: B:241:0x05cc  */
    /* JADX WARN: Removed duplicated region for block: B:306:0x0752  */
    /* JADX WARN: Removed duplicated region for block: B:393:0x09d5  */
    /* JADX WARN: Removed duplicated region for block: B:553:0x0e1b  */
    /* JADX WARN: Removed duplicated region for block: B:99:0x024b  */
    /* JADX WARN: Type inference failed for: r8v32 */
    /* JADX WARN: Type inference failed for: r8v33, types: [int] */
    /* JADX WARN: Type inference failed for: r8v40 */
    /* JADX WARN: Type inference failed for: r8v41 */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 4 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean backupPackageByZip(java.lang.String r35, android.os.ParcelFileDescriptor r36, boolean r37, java.lang.String[] r38, vivo.app.backup.IPackageBackupRestoreObserver r39) {
        /*
            Method dump skipped, instructions count: 3959
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.backupPackageByZip(java.lang.String, android.os.ParcelFileDescriptor, boolean, java.lang.String[], vivo.app.backup.IPackageBackupRestoreObserver):boolean");
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:379:0x08d7
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Removed duplicated region for block: B:148:0x035a  */
    /* JADX WARN: Removed duplicated region for block: B:216:0x04f5  */
    /* JADX WARN: Removed duplicated region for block: B:381:0x08da  */
    /* JADX WARN: Removed duplicated region for block: B:76:0x01d4  */
    /* JADX WARN: Removed duplicated region for block: B:90:0x024f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean backupPackageByZipExpandExternal(java.lang.String r30, android.os.ParcelFileDescriptor r31, boolean r32, java.lang.String[] r33, vivo.app.backup.IPackageBackupRestoreObserver r34) {
        /*
            Method dump skipped, instructions count: 2563
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.backupPackageByZipExpandExternal(java.lang.String, android.os.ParcelFileDescriptor, boolean, java.lang.String[], vivo.app.backup.IPackageBackupRestoreObserver):boolean");
    }

    /* JADX WARN: Removed duplicated region for block: B:149:0x03b9  */
    /* JADX WARN: Removed duplicated region for block: B:208:0x054b  */
    /* JADX WARN: Removed duplicated region for block: B:250:0x067a  */
    /* JADX WARN: Removed duplicated region for block: B:286:0x079b A[Catch: all -> 0x08df, Exception -> 0x08e5, TryCatch #63 {Exception -> 0x08e5, all -> 0x08df, blocks: (B:284:0x0796, B:286:0x079b, B:287:0x07ac), top: B:580:0x0796 }] */
    /* JADX WARN: Removed duplicated region for block: B:287:0x07ac A[Catch: all -> 0x08df, Exception -> 0x08e5, TRY_LEAVE, TryCatch #63 {Exception -> 0x08e5, all -> 0x08df, blocks: (B:284:0x0796, B:286:0x079b, B:287:0x07ac), top: B:580:0x0796 }] */
    /* JADX WARN: Removed duplicated region for block: B:297:0x07de  */
    /* JADX WARN: Removed duplicated region for block: B:303:0x07ec  */
    /* JADX WARN: Removed duplicated region for block: B:368:0x09bf  */
    /* JADX WARN: Removed duplicated region for block: B:417:0x0adc  */
    /* JADX WARN: Removed duplicated region for block: B:479:0x09af A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:482:0x03a8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:487:0x022e A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:88:0x023f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean restorePackageByZip(java.lang.String r29, android.os.ParcelFileDescriptor r30, boolean r31, java.lang.String[] r32, vivo.app.backup.IPackageBackupRestoreObserver r33) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 3082
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.restorePackageByZip(java.lang.String, android.os.ParcelFileDescriptor, boolean, java.lang.String[], vivo.app.backup.IPackageBackupRestoreObserver):boolean");
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:307:0x080e
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX WARN: Removed duplicated region for block: B:131:0x0380  */
    /* JADX WARN: Removed duplicated region for block: B:177:0x04f0  */
    /* JADX WARN: Removed duplicated region for block: B:309:0x0811  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x0211  */
    /* JADX WARN: Removed duplicated region for block: B:80:0x021e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean restoreNoClearByZip(java.lang.String r27, android.os.ParcelFileDescriptor r28, boolean r29, java.lang.String[] r30, vivo.app.backup.IPackageBackupRestoreObserver r31, java.util.List<java.lang.String> r32, java.util.List<java.lang.String> r33, int r34) {
        /*
            Method dump skipped, instructions count: 2336
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.restoreNoClearByZip(java.lang.String, android.os.ParcelFileDescriptor, boolean, java.lang.String[], vivo.app.backup.IPackageBackupRestoreObserver, java.util.List, java.util.List, int):boolean");
    }

    private void killAppProcess(String pkgName, boolean enableDual) {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        if (am != null) {
            am.forceStopPackageAsUserWithMode(pkgName, enableDual ? getDualUserId() : 0, 1);
        } else {
            VSlog.e(TAG, "get am error !");
        }
    }

    public boolean isRunningFromVivoBackup(int fd) throws RemoteException {
        synchronized (this.mParmslist) {
            return this.mParmslist.indexOfKey(fd) >= 0;
        }
    }

    public boolean isDualPackageEnabled(String pkgName) throws RemoteException {
        return DoubleInstanceUtil.isCloneEnabled(pkgName);
    }

    public boolean enableDualPackage(String pkgName) throws RemoteException {
        if (isDualPackageEnabled(pkgName)) {
            return true;
        }
        return DoubleInstanceUtil.enableClone(pkgName);
    }

    public int getDualUserId() {
        return DoubleInstanceUtil.getDualUserId();
    }

    public boolean startConfirmationUi(final int token, String action, int fd) throws RemoteException {
        if (!isRunningFromVivoBackup(fd)) {
            VSlog.e(TAG, "Illegal call startConfirmationUi failed.");
            return false;
        }
        final FullBackupRestoreObserver fullBackupRestoreObserver = new FullBackupRestoreObserver(fd);
        new Thread(new Runnable() { // from class: com.vivo.services.backup.VivoBackupManagerService.2
            @Override // java.lang.Runnable
            public void run() {
                BackupManagerService backupManager = ServiceManager.getService("backup");
                try {
                    backupManager.acknowledgeFullBackupOrRestore(token, true, "", "", fullBackupRestoreObserver);
                } catch (RemoteException e) {
                    VSlog.e(VivoBackupManagerService.TAG, "invoke acknowledgeFullBackupOrRestore failed", e);
                }
            }
        }).start();
        return true;
    }

    /* JADX WARN: Removed duplicated region for block: B:12:0x0036 A[Catch: all -> 0x0038, DONT_GENERATE, TryCatch #1 {, blocks: (B:4:0x0003, B:6:0x000d, B:8:0x001b, B:11:0x002f, B:12:0x0036), top: B:19:0x0003, inners: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void addBackupCompleteSize(long r11, int r13) {
        /*
            r10 = this;
            android.util.SparseArray<com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams> r0 = r10.mParmslist
            monitor-enter(r0)
            android.util.SparseArray<com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams> r1 = r10.mParmslist     // Catch: java.lang.Throwable -> L38
            java.lang.Object r1 = r1.get(r13)     // Catch: java.lang.Throwable -> L38
            com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams r1 = (com.vivo.services.backup.VivoBackupManagerService.BackupRestoreParams) r1     // Catch: java.lang.Throwable -> L38
            if (r1 == 0) goto L36
            long r2 = r1.getCompleteSize()     // Catch: java.lang.Throwable -> L38
            long r2 = r2 + r11
            r1.setCompleteSize(r2)     // Catch: java.lang.Throwable -> L38
            vivo.app.backup.IPackageBackupRestoreObserver r2 = r1.getObserver()     // Catch: java.lang.Throwable -> L38
            if (r2 == 0) goto L36
            vivo.app.backup.IPackageBackupRestoreObserver r3 = r1.getObserver()     // Catch: android.os.RemoteException -> L2e java.lang.Throwable -> L38
            java.lang.String r4 = r1.getCurrentPackage()     // Catch: android.os.RemoteException -> L2e java.lang.Throwable -> L38
            long r6 = r1.getCompleteSize()     // Catch: android.os.RemoteException -> L2e java.lang.Throwable -> L38
            r5 = 0
            r8 = -1
            r3.onProgress(r4, r5, r6, r8)     // Catch: android.os.RemoteException -> L2e java.lang.Throwable -> L38
            goto L36
        L2e:
            r2 = move-exception
            java.lang.String r3 = "VivoBackupManagerService"
            java.lang.String r4 = "cant connect PackageBackupRestoreObserver onProgress."
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> L38
        L36:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L38
            return
        L38:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L38
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.addBackupCompleteSize(long, int):void");
    }

    /* JADX WARN: Removed duplicated region for block: B:12:0x0031 A[Catch: all -> 0x0033, DONT_GENERATE, TryCatch #0 {, blocks: (B:4:0x0003, B:6:0x000d, B:8:0x0016, B:11:0x002a, B:12:0x0031), top: B:17:0x0003, inners: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void postRestoreCompleteSize(long r11, int r13) {
        /*
            r10 = this;
            android.util.SparseArray<com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams> r0 = r10.mParmslist
            monitor-enter(r0)
            android.util.SparseArray<com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams> r1 = r10.mParmslist     // Catch: java.lang.Throwable -> L33
            java.lang.Object r1 = r1.get(r13)     // Catch: java.lang.Throwable -> L33
            com.vivo.services.backup.VivoBackupManagerService$BackupRestoreParams r1 = (com.vivo.services.backup.VivoBackupManagerService.BackupRestoreParams) r1     // Catch: java.lang.Throwable -> L33
            if (r1 == 0) goto L31
            r1.setCompleteSize(r11)     // Catch: java.lang.Throwable -> L33
            vivo.app.backup.IPackageBackupRestoreObserver r2 = r1.getObserver()     // Catch: java.lang.Throwable -> L33
            if (r2 == 0) goto L31
            vivo.app.backup.IPackageBackupRestoreObserver r3 = r1.getObserver()     // Catch: android.os.RemoteException -> L29 java.lang.Throwable -> L33
            java.lang.String r4 = r1.getCurrentPackage()     // Catch: android.os.RemoteException -> L29 java.lang.Throwable -> L33
            long r6 = r1.getCompleteSize()     // Catch: android.os.RemoteException -> L29 java.lang.Throwable -> L33
            r5 = 0
            r8 = -1
            r3.onProgress(r4, r5, r6, r8)     // Catch: android.os.RemoteException -> L29 java.lang.Throwable -> L33
            goto L31
        L29:
            r2 = move-exception
            java.lang.String r3 = "VivoBackupManagerService"
            java.lang.String r4 = "cant connect PackageBackupRestoreObserver onProgress."
            vivo.util.VSlog.e(r3, r4)     // Catch: java.lang.Throwable -> L33
        L31:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L33
            return
        L33:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L33
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.backup.VivoBackupManagerService.postRestoreCompleteSize(long, int):void");
    }

    public void onAgentBackupZipComplete(int fd, long result) {
        VSlog.d(TAG, "onAgentBackupZipComplete, fd=" + fd);
        synchronized (this.mParmslist) {
            BackupRestoreParams params = this.mParmslist.get(fd);
            if (params != null && params.getLatch() != null) {
                params.getLatch().countDown();
            }
        }
    }

    public void onAgentRestoreZipComplete(int fd, long result) {
        VSlog.d(TAG, "onAgentRestoreZipComplete, fd=" + fd);
        synchronized (this.mParmslist) {
            BackupRestoreParams params = this.mParmslist.get(fd);
            if (params != null && params.getLatch() != null) {
                params.getLatch().countDown();
            }
        }
    }

    public String[] getRestoreCmdList(int fd) {
        synchronized (this.mParmslist) {
            BackupRestoreParams params = this.mParmslist.get(fd);
            if (params != null) {
                return params.getCmdList();
            }
            return null;
        }
    }

    public void onError(int error, int fd) {
        String str;
        String str2;
        VSlog.d(TAG, "onError, error=" + error + " , fd=" + fd);
        synchronized (this.mParmslist) {
            BackupRestoreParams params = this.mParmslist.get(fd);
            if (params != null) {
                params.setResult(false);
                if (params.getObserver() != null) {
                    String currentPackage = params.getCurrentPackage();
                    try {
                        try {
                            params.getObserver().onError(currentPackage, 0, error);
                        } catch (RemoteException e) {
                            VSlog.d(TAG, "cant connect PackageBackupRestoreObserver onError.");
                            if (this.mParmslist.indexOfKey(fd) >= 0 && this.mFdMap.containsKey(currentPackage)) {
                                this.mParmslist.remove(fd);
                                this.mFdMap.remove(currentPackage);
                                str = TAG;
                                str2 = "======== onError ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + fd + " ,paramsList size == " + this.mParmslist.size();
                            }
                        }
                        if (this.mParmslist.indexOfKey(fd) >= 0 && this.mFdMap.containsKey(currentPackage)) {
                            this.mParmslist.remove(fd);
                            this.mFdMap.remove(currentPackage);
                            str = TAG;
                            str2 = "======== onError ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + fd + " ,paramsList size == " + this.mParmslist.size();
                            VSlog.d(str, str2);
                        }
                    } catch (Throwable th) {
                        if (this.mParmslist.indexOfKey(fd) >= 0 && this.mFdMap.containsKey(currentPackage)) {
                            this.mParmslist.remove(fd);
                            this.mFdMap.remove(currentPackage);
                            VSlog.d(TAG, "======== onError ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + fd + " ,paramsList size == " + this.mParmslist.size());
                        }
                        throw th;
                    }
                }
            }
        }
    }

    public void putFdByToken(int token, int fd) throws RemoteException {
        if (!isFdMapContainsKey(Integer.valueOf(token))) {
            Integer tempFd = new Integer(fd);
            this.mFdMap.put(Integer.valueOf(token), tempFd);
        }
    }

    public int getFdByToken(int token) throws RemoteException {
        Integer fd;
        if (this.mFdMap != null && (fd = this.mFdMap.get(Integer.valueOf(token))) != null) {
            return fd.intValue();
        }
        return -1;
    }

    public void removeToken(int token) throws RemoteException {
        if (isFdMapContainsKey(Integer.valueOf(token))) {
            this.mFdMap.remove(Integer.valueOf(token));
        }
    }

    public int getFdByPkg(String pkg) throws RemoteException {
        Integer fd;
        if (this.mFdMap != null && (fd = this.mFdMap.get(pkg)) != null) {
            return fd.intValue();
        }
        return -1;
    }

    public void setDualUserByPkg(String pkg, boolean isDualUser) throws PackageManager.NameNotFoundException, RemoteException {
        try {
            this.mContext.getPackageManager().getPackageInfo(pkg, 256);
            if (this.mDualUserMap != null) {
                Boolean tempIsDualUser = new Boolean(isDualUser);
                this.mDualUserMap.put(pkg, tempIsDualUser);
            }
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "setDualUserByPkg error, pkg " + pkg + " not installed");
        }
    }

    public boolean isDualUserByPkg(String pkg) throws RemoteException {
        Boolean tempIsDualUser;
        if (this.mDualUserMap != null && (tempIsDualUser = this.mDualUserMap.get(pkg)) != null) {
            return tempIsDualUser.booleanValue();
        }
        return false;
    }

    public int getSingleUserType(String pkg) throws RemoteException {
        Integer type;
        if (this.mSingleUserMap != null && (type = this.mSingleUserMap.get(pkg)) != null) {
            return type.intValue();
        }
        return 0;
    }

    public boolean setSingleUserType(String pkg, int type) throws PackageManager.NameNotFoundException, RemoteException {
        try {
            this.mContext.getPackageManager().getPackageInfo(pkg, 256);
            if (this.mSingleUserMap != null && type >= 0 && type <= 2) {
                VSlog.e(TAG, "setDualUserByPkg , pkg :" + pkg + " ,type: " + type);
                this.mSingleUserMap.put(pkg, Integer.valueOf(type));
                return true;
            }
            return false;
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "setDualUserByPkg error, pkg " + pkg + " not installed");
            return false;
        }
    }

    public boolean isFdMapContainsKey(Object key) {
        if (this.mFdMap != null && key != null) {
            return this.mFdMap.containsKey(key);
        }
        return false;
    }

    public void setDirFullBackupEnable(boolean isEnabled) throws RemoteException {
        VSlog.d(TAG, "setDirFullBackupEnable, isEnabled: " + isEnabled);
        this.mDirFullBackupEnable = isEnabled;
    }

    public void setDirFullBackupEnableByPackage(String pkgName, boolean isEnabled) throws PackageManager.NameNotFoundException, RemoteException {
        VSlog.d(TAG, "setDirFullBackupEnableByPackage, pkg: " + pkgName + ", enable: " + isEnabled);
        if (isEnabled) {
            try {
                this.mContext.getPackageManager().getPackageInfo(pkgName, 256);
                if (this.mFullBackupEnableMap != null) {
                    this.mFullBackupEnableMap.add(pkgName);
                    return;
                }
                return;
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.d(TAG, "setDirFullBackupEnable error, pkg " + pkgName + " not installed");
                return;
            }
        }
        if (this.mFullBackupEnableMap != null && this.mFullBackupEnableMap.contains(pkgName)) {
            this.mFullBackupEnableMap.remove(pkgName);
        }
    }

    public boolean getDirFullBackupEnable() {
        return this.mDirFullBackupEnable;
    }

    public boolean getDirFullBackupEnableByPackage(String pkgName) {
        if (0 != 0 || this.mFullBackupEnableMap == null || !this.mFullBackupEnableMap.contains(pkgName)) {
            return false;
        }
        return true;
    }

    public void setVivoBackupDir(Map customizeBackupDirMap) throws RemoteException {
        VSlog.d(TAG, "setVivoBackupDir, map: " + customizeBackupDirMap);
        this.mCustomizeBackupDirMap = customizeBackupDirMap;
    }

    public void setVivoBackupDirByPackage(String pkgName, Map customizeBackupDirMap) throws RemoteException {
        VSlog.d(TAG, "setVivoBackupDirByPackage, pkgName: " + pkgName + ", map: " + customizeBackupDirMap);
        if (customizeBackupDirMap == null) {
            this.mCustomizePackageBackupDirMap.remove(pkgName);
        } else {
            this.mCustomizePackageBackupDirMap.put(pkgName, customizeBackupDirMap);
        }
    }

    public void setVivoRestoreDir(Map customizeRestoreDirMap) throws RemoteException {
        VSlog.d(TAG, "setVivoRestoreDir, map: " + customizeRestoreDirMap);
        this.mCustomizeRestoreDirMap = customizeRestoreDirMap;
    }

    public void setVivoRestoreDirByPackage(String pkgName, Map customizeRestoreDirMap) throws RemoteException {
        VSlog.d(TAG, "setVivoRestoreDirByPackage, pkgName: " + pkgName + ", map: " + customizeRestoreDirMap);
        if (customizeRestoreDirMap == null) {
            this.mCustomizePackageRestoreDirMap.remove(pkgName);
        } else {
            this.mCustomizePackageRestoreDirMap.put(pkgName, customizeRestoreDirMap);
        }
    }

    public List<String> getDataDataExcludeDirByPackage(String pkgName) {
        VSlog.d(TAG, "getDataDataExcludeDirByPackage, pkg: " + pkgName + ", packege enabled: " + getDirFullBackupEnableByPackage(pkgName) + ", all enabled: " + getDirFullBackupEnable());
        if (!this.mPackageDataDataExcludeDir.containsKey(pkgName)) {
            VSlog.w(TAG, "getDataDataExcludeDirByPackage no result, pkgName: " + pkgName);
            return null;
        }
        return this.mPackageDataDataExcludeDir.get(pkgName);
    }

    public List<String> getAndroidDataExcludeDirByPackage(String pkgName) {
        VSlog.d(TAG, "getAndroidDataExcludeDirByPackage, pkg: " + pkgName + ", packege enabled: " + getDirFullBackupEnableByPackage(pkgName) + ", all enabled: " + getDirFullBackupEnable());
        if (!this.mPackageAndroidDataExcludeDir.containsKey(pkgName)) {
            VSlog.w(TAG, "getAndroidDataExcludeDirByPackage no result, pkgName: " + pkgName);
            return null;
        }
        return this.mPackageAndroidDataExcludeDir.get(pkgName);
    }

    public List<String> getDataDataRestoreIgnoreDirByPackage(String pkgName) {
        VSlog.d(TAG, "getDataDataRestoreIgnoreDirByPackage, pkg: " + pkgName + ", packege enabled: " + getDirFullBackupEnableByPackage(pkgName) + ", all enabled: " + getDirFullBackupEnable());
        if (!this.mPackageDataDataRestoreIgnoreDir.containsKey(pkgName)) {
            VSlog.w(TAG, "getDataDataRestoreIgnoreDirByPackage no result, pkgName: " + pkgName);
            return null;
        }
        return this.mPackageDataDataRestoreIgnoreDir.get(pkgName);
    }

    public List<String> getAndroidDataRestoreIgnoreDirByPackage(String pkgName) {
        VSlog.d(TAG, "getAndroidDataRestoreIgnoreDirByPackage, pkg: " + pkgName + ", packege enabled: " + getDirFullBackupEnableByPackage(pkgName) + ", all enabled: " + getDirFullBackupEnable());
        if (!this.mPackageAndroidDataRestoreIgnoreDir.containsKey(pkgName)) {
            VSlog.w(TAG, "getAndroidDataRestoreIgnoreDirByPackage no result, pkgName: " + pkgName);
            return null;
        }
        return this.mPackageAndroidDataRestoreIgnoreDir.get(pkgName);
    }

    public boolean setRestoreSkipWaitSp(boolean b) {
        this.mEnableSkipWaitSp = b;
        return b;
    }

    public boolean isRestoreSkipWaitSp() {
        return this.mEnableSkipWaitSp;
    }

    public boolean setPackageDataCleared(String pkg) throws PackageManager.NameNotFoundException {
        try {
            this.mContext.getPackageManager().getPackageInfo(pkg, 256);
            if (this.mClearedPackages == null) {
                return false;
            }
            this.mClearedPackages.add(pkg);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "setPackageDataCleared error, pkg " + pkg + " not installed");
            return false;
        }
    }

    public void removeClearedPackage(String pkg) {
        if (this.mClearedPackages != null && this.mClearedPackages.contains(pkg)) {
            this.mClearedPackages.remove(pkg);
        }
    }

    public boolean isPackageDataCleared(String pkg) {
        if (this.mClearedPackages == null || !this.mClearedPackages.contains(pkg)) {
            return false;
        }
        return true;
    }

    public boolean setParallelBackupEnable(boolean enable) {
        VSlog.d(TAG, "setParallelBackupEnable: " + enable + ", last enable status: " + this.mParallelBackupEnable + ", calling uid: " + Binder.getCallingUid());
        this.mParallelBackupEnable = enable;
        return true;
    }

    public boolean isParallelBackupEnabled() {
        return this.mParallelBackupEnable;
    }

    public boolean setFileFilterFlag(int flag) {
        VSlog.d(TAG, "setFileFilterFlag: " + flag + ", last flag: " + this.mFileFilterFlag + ", calling uid: " + Binder.getCallingUid());
        this.mFileFilterFlag = flag;
        return true;
    }

    public int getFileFilterFlag() {
        return this.mFileFilterFlag;
    }

    public boolean isDataDataFileFilterEnable() {
        return (this.mFileFilterFlag & 2) != 0;
    }

    public boolean isAndroidDataFileFilterEnable() {
        return (this.mFileFilterFlag & 1) != 0;
    }

    private void parseCustomizeBackupDir(String pkgName) {
        Map<String, List<String>> map = this.mCustomizePackageBackupDirMap.get(pkgName);
        VSlog.d(TAG, "parseCustomizeBackupDir, pkgName: " + pkgName + ", map: " + map + ", mCustomizeBackupDirMap: " + this.mCustomizeBackupDirMap);
        if (map == null) {
            map = this.mCustomizeBackupDirMap;
        }
        if (map != null && !map.isEmpty()) {
            this.mPackageAndroidDataExcludeDir.put(pkgName, map.get(KEY_EXCLUDE_ANDORID_DATA_BACKUP_DIR));
            this.mPackageDataDataExcludeDir.put(pkgName, map.get(KEY_EXCLUDE_DATA_DATA_BACKUP_DIR));
        } else {
            this.mPackageAndroidDataExcludeDir.remove(pkgName);
            this.mPackageDataDataExcludeDir.remove(pkgName);
            VSlog.w(TAG, "parseCustomizeBackupDir, no custom dirs, pkgName: " + pkgName);
        }
    }

    private void parseCustomizeRestoreDir(String pkgName) {
        Map<String, List<String>> map = this.mCustomizePackageRestoreDirMap.get(pkgName);
        VSlog.d(TAG, "parseCustomizeRestoreDir, pkgName: " + pkgName + ", map: " + map + ", mCustomizeRestoreDirMap: " + this.mCustomizeRestoreDirMap);
        if (map == null) {
            map = this.mCustomizeRestoreDirMap;
        }
        if (map != null && !map.isEmpty()) {
            this.mPackageAndroidDataRestoreIgnoreDir.put(pkgName, map.get(KEY_EXCLUDE_ANDORID_DATA_RESTORE_DIR));
            this.mPackageDataDataRestoreIgnoreDir.put(pkgName, map.get(KEY_EXCLUDE_DATA_DATA_RESTORE_DIR));
        } else {
            this.mPackageAndroidDataRestoreIgnoreDir.remove(pkgName);
            this.mPackageDataDataRestoreIgnoreDir.remove(pkgName);
            VSlog.w(TAG, "parseCustomizeRestoreDir, no custom dirs, pkgName: " + pkgName);
        }
    }

    private void printPathList(String content, String packageName, List<String> list) {
        if (list == null || list.size() == 0) {
            return;
        }
        for (String s : list) {
            VSlog.d(TAG, "content: " + content + ", package: " + packageName + ", path: " + s);
        }
    }

    public int generateRandomIntegerToken() {
        int token = this.mTokenGenerator.nextInt();
        if (token < 0) {
            token = -token;
        }
        return (token & (-256)) | (this.mNextToken.incrementAndGet() & 255);
    }

    public class FullBackupRestoreObserver extends IFullBackupRestoreObserver.Stub {
        int callerFd;

        public FullBackupRestoreObserver(int fd) {
            this.callerFd = fd;
        }

        public void onStartBackup() {
        }

        public void onBackupPackage(String pkgName) {
            synchronized (VivoBackupManagerService.this.mParmslist) {
                BackupRestoreParams params = (BackupRestoreParams) VivoBackupManagerService.this.mParmslist.get(this.callerFd);
                if (params != null && params.getObserver() != null) {
                    try {
                        params.getObserver().onStart(params.getCurrentPackage(), 0);
                    } catch (RemoteException e) {
                        VSlog.e(VivoBackupManagerService.TAG, "cant connect PackageBackupRestoreObserver backup onBackupPackage.");
                    }
                }
            }
        }

        public void onEndBackup() {
            synchronized (VivoBackupManagerService.this.mParmslist) {
                BackupRestoreParams params = (BackupRestoreParams) VivoBackupManagerService.this.mParmslist.get(this.callerFd);
                if (params != null && params.getObserver() != null) {
                    try {
                        params.getObserver().onEnd(params.getCurrentPackage(), 0);
                    } catch (RemoteException e) {
                        VSlog.d(VivoBackupManagerService.TAG, "cant connect PackageBackupRestoreObserver backup onEndBackup.");
                    }
                }
            }
        }

        public void onStartRestore() {
        }

        public void onRestorePackage(String pkgName) {
            synchronized (VivoBackupManagerService.this.mParmslist) {
                BackupRestoreParams params = (BackupRestoreParams) VivoBackupManagerService.this.mParmslist.get(this.callerFd);
                if (params != null && params.getObserver() != null) {
                    try {
                        params.getObserver().onStart(params.getCurrentPackage(), 0);
                    } catch (RemoteException e) {
                        VSlog.d(VivoBackupManagerService.TAG, "cant connect PackagBackupRestoreObserver onRestorePackage");
                    }
                }
            }
        }

        public void onEndRestore() {
            synchronized (VivoBackupManagerService.this.mParmslist) {
                BackupRestoreParams params = (BackupRestoreParams) VivoBackupManagerService.this.mParmslist.get(this.callerFd);
                if (params != null && params.getObserver() != null) {
                    try {
                        params.getObserver().onEnd(params.getCurrentPackage(), 0);
                    } catch (RemoteException e) {
                        VSlog.d(VivoBackupManagerService.TAG, "cant connect PackageBackupRestoreObserver restore onEndRestore.");
                    }
                }
            }
        }

        public void onTimeout() {
            String str;
            String str2;
            VSlog.d(VivoBackupManagerService.TAG, "onTimeout");
            synchronized (VivoBackupManagerService.this.mParmslist) {
                BackupRestoreParams params = (BackupRestoreParams) VivoBackupManagerService.this.mParmslist.get(this.callerFd);
                if (params != null) {
                    params.setResult(false);
                    if (params.getObserver() != null) {
                        String currentPackage = params.getCurrentPackage();
                        try {
                            try {
                                params.getObserver().onError(currentPackage, 0, VivoBackupManagerService.ERROR_TIMEOUT);
                            } catch (Throwable th) {
                                if (VivoBackupManagerService.this.mParmslist.indexOfKey(this.callerFd) >= 0 && VivoBackupManagerService.this.mFdMap.containsKey(currentPackage)) {
                                    VivoBackupManagerService.this.mParmslist.remove(this.callerFd);
                                    VivoBackupManagerService.this.mFdMap.remove(currentPackage);
                                    VSlog.d(VivoBackupManagerService.TAG, "======== onTimeout ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + this.callerFd + " ,paramsList size == " + VivoBackupManagerService.this.mParmslist.size());
                                }
                                throw th;
                            }
                        } catch (RemoteException e) {
                            VSlog.d(VivoBackupManagerService.TAG, "cant connect PackageBackupRestoreObserver onTimeout.");
                            if (VivoBackupManagerService.this.mParmslist.indexOfKey(this.callerFd) >= 0 && VivoBackupManagerService.this.mFdMap.containsKey(currentPackage)) {
                                VivoBackupManagerService.this.mParmslist.remove(this.callerFd);
                                VivoBackupManagerService.this.mFdMap.remove(currentPackage);
                                str = VivoBackupManagerService.TAG;
                                str2 = "======== onTimeout ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + this.callerFd + " ,paramsList size == " + VivoBackupManagerService.this.mParmslist.size();
                            }
                        }
                        if (VivoBackupManagerService.this.mParmslist.indexOfKey(this.callerFd) >= 0 && VivoBackupManagerService.this.mFdMap.containsKey(currentPackage)) {
                            VivoBackupManagerService.this.mParmslist.remove(this.callerFd);
                            VivoBackupManagerService.this.mFdMap.remove(currentPackage);
                            str = VivoBackupManagerService.TAG;
                            str2 = "======== onTimeout ======== , " + currentPackage + ", total: " + params.getCompleteSize() + ", remove params , fd == : " + this.callerFd + " ,paramsList size == " + VivoBackupManagerService.this.mParmslist.size();
                            VSlog.d(str, str2);
                        }
                    }
                }
            }
        }
    }

    class BackupZipRunner implements Runnable {
        IBackupAgent mAgent;
        boolean mAsDual;
        String[] mDirs;
        int mFd;
        IVivoBackupManager mListener;
        ParcelFileDescriptor mPipe;
        String mPkgName;

        BackupZipRunner(IVivoBackupManager listener, int fd, ParcelFileDescriptor pipe, String pkgName, String[] dirs, boolean asDual, IBackupAgent agent) {
            this.mListener = listener;
            this.mPkgName = pkgName;
            this.mPipe = pipe;
            this.mDirs = dirs;
            this.mAgent = agent;
            this.mAsDual = asDual;
            this.mFd = fd;
        }

        @Override // java.lang.Runnable
        public void run() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
            try {
                VivoBackupReflectUtil.callDoBackupByZip(this.mAgent, this.mFd, this.mPipe, this.mDirs, this.mAsDual, this.mListener);
            } catch (RemoteException e) {
                VSlog.e(VivoBackupManagerService.TAG, "Remote agent vanished during backupZip " + this.mPkgName);
            }
        }
    }

    class BackupZipRunnerExteranl implements Runnable {
        IBackupAgent mAgent;
        String[] mDirs;
        int mFd;
        boolean mIsExternal;
        IVivoBackupManager mListener;
        ParcelFileDescriptor mPipe;
        String mPkgName;

        BackupZipRunnerExteranl(IVivoBackupManager listener, int fd, ParcelFileDescriptor pipe, String pkgName, String[] dirs, boolean isExternal, IBackupAgent agent) {
            this.mListener = listener;
            this.mPkgName = pkgName;
            this.mPipe = pipe;
            this.mDirs = dirs;
            this.mAgent = agent;
            this.mIsExternal = isExternal;
            this.mFd = fd;
        }

        @Override // java.lang.Runnable
        public void run() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
            try {
                VivoBackupReflectUtil.callDoBackupByZipExternal(this.mAgent, this.mFd, this.mPipe, this.mDirs, this.mIsExternal, this.mListener, this.mPkgName);
            } catch (RemoteException e) {
                VSlog.e(VivoBackupManagerService.TAG, "Remote agent vanished during backupZipExternal " + this.mPkgName);
            }
        }
    }

    class RestoreZipRunner implements Runnable {
        IBackupAgent mAgent;
        String[] mCmdList;
        int mFd;
        IVivoBackupManager mListener;
        ParcelFileDescriptor mPipe;
        String mPkgName;

        RestoreZipRunner(IVivoBackupManager listener, int fd, ParcelFileDescriptor pipe, String pkgName, IBackupAgent agent, String[] cmdList) {
            this.mListener = listener;
            this.mPkgName = pkgName;
            this.mPipe = pipe;
            this.mAgent = agent;
            this.mCmdList = cmdList;
            this.mFd = fd;
        }

        @Override // java.lang.Runnable
        public void run() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
            try {
                VivoBackupReflectUtil.callDoRestoreByZip(this.mAgent, this.mFd, this.mPipe, this.mListener, this.mCmdList);
            } catch (RemoteException e) {
                VSlog.e(VivoBackupManagerService.TAG, "Remote agent vanished during RestoreZip " + this.mPkgName);
            }
        }
    }

    class RestoreAndroidPathZipRunner implements Runnable {
        IBackupAgent mAgent;
        int mBufferSize;
        String[] mCmdList;
        int mFd;
        IVivoBackupManager mListener;
        List<String> mNewPath;
        List<String> mOldPath;
        ParcelFileDescriptor mPipe;
        String mPkgName;

        RestoreAndroidPathZipRunner(IVivoBackupManager listener, int fd, ParcelFileDescriptor pipe, String pkgName, IBackupAgent agent, String[] cmdList, List<String> oldPath, List<String> newPath, int bufferSize) {
            this.mListener = listener;
            this.mPkgName = pkgName;
            this.mPipe = pipe;
            this.mAgent = agent;
            this.mCmdList = cmdList;
            this.mFd = fd;
            this.mOldPath = oldPath;
            this.mNewPath = newPath;
            this.mBufferSize = bufferSize;
        }

        @Override // java.lang.Runnable
        public void run() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
            try {
                VivoBackupReflectUtil.callDoRestoreAndroidPathByZip(this.mAgent, this.mFd, this.mPipe, this.mListener, this.mCmdList, this.mOldPath, this.mNewPath, this.mBufferSize);
            } catch (RemoteException e) {
                VSlog.e(VivoBackupManagerService.TAG, "Remote agent vanished during RestoreZip " + this.mPkgName);
            }
        }
    }

    public class BackupRestoreParams {
        private String currentPackage;
        private IPackageBackupRestoreObserver packageBackupRestoreObserver;
        private long completeSize = 0;
        private String[] cmdList = null;
        private CountDownLatch mLatch = null;
        private boolean result = true;

        public BackupRestoreParams(String pkg, IPackageBackupRestoreObserver observer) {
            this.currentPackage = pkg;
            this.packageBackupRestoreObserver = observer;
        }

        public long setCompleteSize(long size) {
            this.completeSize = size;
            return this.completeSize;
        }

        public IPackageBackupRestoreObserver setObserver(IPackageBackupRestoreObserver observer) {
            this.packageBackupRestoreObserver = observer;
            return this.packageBackupRestoreObserver;
        }

        public String setCurrentPackage(String pkg) {
            this.currentPackage = pkg;
            return this.currentPackage;
        }

        public String[] setCmdList(String[] list) {
            this.cmdList = list;
            return this.cmdList;
        }

        public long getCompleteSize() {
            return this.completeSize;
        }

        public IPackageBackupRestoreObserver getObserver() {
            return this.packageBackupRestoreObserver;
        }

        public String getCurrentPackage() {
            return this.currentPackage;
        }

        public String[] getCmdList() {
            return this.cmdList;
        }

        public CountDownLatch getLatch() {
            return this.mLatch;
        }

        public CountDownLatch setLatch(CountDownLatch latch) {
            this.mLatch = latch;
            return this.mLatch;
        }

        public boolean getResult() {
            return this.result;
        }

        public boolean setResult(boolean ret) {
            this.result = ret;
            return this.result;
        }
    }
}
