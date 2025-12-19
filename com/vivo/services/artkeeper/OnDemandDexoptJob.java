package com.vivo.services.artkeeper;

import android.apphibernation.AppHibernationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.CancellationSignal;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.UserHandle;
import android.os.WorkSource;
import android.text.TextUtils;
import android.util.Pair;
import com.android.server.LocalManagerRegistry;
import com.android.server.pm.DexOptHelper;
import com.android.server.pm.PackageManagerLocal;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.pm.pkg.AndroidPackageSplit;
import com.android.server.pm.pkg.PackageState;
import com.android.server.power.stats.VivoBatteryStats;
import com.vivo.appstatistic.IAppTopUsageManager;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.scene.list.CompileScene;
import com.vivo.services.rms.Platform;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.app.artkeeper.IVivoDexoptStatusCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class OnDemandDexoptJob {
    public static final int DEXOPT_CANCELLED = 40;
    public static final int DEXOPT_FAILED = 30;
    public static final int DEXOPT_PERFORMED = 20;
    public static final int DEXOPT_SKIPPED = 10;
    private static final String TAG = "OnDemandDexoptJob";
    private static final double highPerfMultiplierOnBaseline = 0.66d;
    private static final double lowPerfMultiplierOnBaseline = 1.5d;
    static List<String> sPkgsAlwaysInFront;
    private final Injector mInjector;
    private static final long WAKE_LOCK_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(120);
    private static Map<String, Integer> pkgSpeedDexoptTimeInSecBaseline = new HashMap();
    private CancellationSignal mCancellationSignal = null;
    private CompletableFuture<Boolean> mDexoptingJob = null;
    private IVivoDexoptStatusCallback mDexoptStatusCallback = null;
    private volatile boolean mDexoptForegroundStatus = false;
    private IBinder.DeathRecipient mDexoptStatusCallbackDeathRecipient = new IBinder.DeathRecipient() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied(IBinder who) {
            VSlog.w(OnDemandDexoptJob.TAG, "Binder died: " + who);
            OnDemandDexoptJob.this.cancel();
        }
    };

    static {
        pkgSpeedDexoptTimeInSecBaseline.put("com.tencent.mm", 120);
        pkgSpeedDexoptTimeInSecBaseline.put("com.tencent.mobileqq", 30);
        pkgSpeedDexoptTimeInSecBaseline.put("com.xunmeng.pinduoduo", 30);
        pkgSpeedDexoptTimeInSecBaseline.put("com.google.android.gms", 120);
        sPkgsAlwaysInFront = new ArrayList();
        sPkgsAlwaysInFront.add("com.vivo.calculator");
        sPkgsAlwaysInFront.add("com.android.bbkcalculator");
        sPkgsAlwaysInFront.add("com.android.BBKClock");
        sPkgsAlwaysInFront.add("com.android.deskclock");
        sPkgsAlwaysInFront.add("com.bbk.calendar");
        sPkgsAlwaysInFront.add("com.vivo.Tips ");
        sPkgsAlwaysInFront.add("com.vivo.weather");
        sPkgsAlwaysInFront.add("com.vivo.browser.novel.widget");
        sPkgsAlwaysInFront.add("com.android.filemanager");
        sPkgsAlwaysInFront.add("com.mediatek.filemanager");
        sPkgsAlwaysInFront.add("com.android.mms.service");
        sPkgsAlwaysInFront.add("com.vivo.feedback");
        sPkgsAlwaysInFront.add("com.bbk.iqoo.feedback");
        sPkgsAlwaysInFront.add("com.android.bbk.locks");
        sPkgsAlwaysInFront.add("com.android.bbk.lockscreen3");
        sPkgsAlwaysInFront.add("com.vivo.compass");
        sPkgsAlwaysInFront.add("com.vivo.widget.iot");
        sPkgsAlwaysInFront.add("com.vivo.smartremote");
        sPkgsAlwaysInFront.add("com.vivo.widget.vhome");
        sPkgsAlwaysInFront.add("com.vivo.website");
        sPkgsAlwaysInFront.add("com.android.stk");
        sPkgsAlwaysInFront.add("com.vivo.base.vtouch");
        sPkgsAlwaysInFront.add("com.vivo.wallet.appwidget");
        sPkgsAlwaysInFront.add("com.vivo.soundrecorder");
        sPkgsAlwaysInFront.add("com.android.bbksoundrecorder");
        sPkgsAlwaysInFront.add("com.vivo.vivoconsole");
        sPkgsAlwaysInFront.add("com.vivo.sosappwidget");
        sPkgsAlwaysInFront.add("com.vivo.easyshare");
        sPkgsAlwaysInFront.add("com.vivo.familycare.widget");
        sPkgsAlwaysInFront.add("com.vivo.translator");
        sPkgsAlwaysInFront.add("com.vivo.childrenmode");
        sPkgsAlwaysInFront.add("com.vivo.email");
        sPkgsAlwaysInFront.add("com.chaozh.iReader");
        sPkgsAlwaysInFront.add("com.android.contacts");
    }

    public OnDemandDexoptJob(Context context) {
        this.mInjector = new Injector(context);
    }

    public List<String> getDexoptPackages() {
        return getDexoptPackagesAndSort();
    }

    public int getDexoptEstimatedTimeInMinutes() {
        List<String> dexoptPackages = getDexoptPackagesInternal();
        if (dexoptPackages == null) {
            return -1;
        }
        int dexoptPackagesSize = dexoptPackages.size();
        double d = 2.25d;
        double estimatedTimeInSeconds = dexoptPackagesSize * 2.25d;
        for (Map.Entry<String, Integer> pkgSpeedDexoptTime : pkgSpeedDexoptTimeInSecBaseline.entrySet()) {
            String specialPackage = pkgSpeedDexoptTime.getKey();
            if (specialPackage != null && dexoptPackages.contains(specialPackage)) {
                estimatedTimeInSeconds = (estimatedTimeInSeconds - d) + pkgSpeedDexoptTime.getValue().intValue();
            }
            d = 2.25d;
        }
        if (Platform.isHighPerfDevice()) {
            estimatedTimeInSeconds *= highPerfMultiplierOnBaseline;
        } else if (!Platform.isMiddlePerfDevice()) {
            estimatedTimeInSeconds *= lowPerfMultiplierOnBaseline;
        }
        int estimatedTimeInMinutes = (int) Math.ceil(estimatedTimeInSeconds / 60.0d);
        VSlog.d(TAG, "dexoptPackagesSize: " + dexoptPackagesSize + ", estimatedTimeInMinutes: " + estimatedTimeInMinutes);
        return estimatedTimeInMinutes;
    }

    public synchronized boolean notifyDexoptForegroundStatus(boolean foreground) {
        if (this.mDexoptingJob == null) {
            VSlog.e(TAG, "failed notifyDexoptForegroundStatus: onDemandDexoptJob is not running");
            return false;
        }
        if (foreground == this.mDexoptForegroundStatus) {
            return true;
        }
        this.mDexoptForegroundStatus = foreground;
        notifyChangeDexoptForegroundStatus(foreground);
        return true;
    }

    private boolean notifyChangeDexoptForegroundStatus(boolean foreground) {
        if (!foreground) {
            QoSInjectorImpl.getInstance().notifyChangeMaxMinPolicy(16384, 3, 1);
        } else {
            QoSInjectorImpl.getInstance().notifyChangeMaxMinPolicy(16384, 4, 2);
        }
        return true;
    }

    public synchronized boolean cancel() {
        if (this.mDexoptingJob == null) {
            VSlog.e(TAG, "onDemandDexoptJob is not running");
            return false;
        }
        if (this.mCancellationSignal != null) {
            this.mCancellationSignal.cancel();
        }
        this.mDexoptStatusCallback = null;
        VSlog.d(TAG, "onDemandDexoptJob cancelled.");
        return true;
    }

    public synchronized boolean start(IVivoDexoptStatusCallback callback) {
        if (this.mDexoptingJob != null) {
            VSlog.e(TAG, "onDemandDexoptJob is already running");
            return false;
        }
        if (callback == null) {
            VSlog.e(TAG, "no dexopt callback");
            return false;
        }
        try {
            callback.asBinder().linkToDeath(this.mDexoptStatusCallbackDeathRecipient, 0);
            this.mDexoptStatusCallback = callback;
            this.mDexoptForegroundStatus = true;
            new CompletableFuture();
            this.mDexoptingJob = CompletableFuture.supplyAsync(new Supplier() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda0
                @Override // java.util.function.Supplier
                public final Object get() {
                    return this.f$0.lambda$start$0();
                }
            }, this.mInjector.getDexoptExecutor());
            return true;
        } catch (RemoteException e) {
            VSlog.e(TAG, "Failed to link to death " + e);
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Boolean lambda$start$0() {
        int callingUid = Binder.getCallingUid();
        PowerManager.WakeLock wakeLock = null;
        try {
            try {
                PowerManager powerManager = this.mInjector.getPowerManager();
                wakeLock = powerManager.newWakeLock(1, TAG);
                wakeLock.setWorkSource(new WorkSource(callingUid));
                wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
                Boolean boolValueOf = Boolean.valueOf(run());
                synchronized (this) {
                    this.mDexoptingJob = null;
                    this.mCancellationSignal = null;
                }
                if (wakeLock != null) {
                    wakeLock.release();
                }
                return boolValueOf;
            } catch (Exception e) {
                VSlog.e(TAG, "Fatal error " + e);
                synchronized (this) {
                    this.mDexoptingJob = null;
                    this.mCancellationSignal = null;
                    if (wakeLock != null) {
                        wakeLock.release();
                    }
                    return false;
                }
            }
        } catch (Throwable th) {
            synchronized (this) {
                this.mDexoptingJob = null;
                this.mCancellationSignal = null;
                if (wakeLock != null) {
                    wakeLock.release();
                }
                throw th;
            }
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:28:0x00a1, code lost:
    
        vivo.util.VSlog.e(com.vivo.services.artkeeper.OnDemandDexoptJob.TAG, "DexoptStatusCallback binder died. Stop onDemandDexoptJob.");
        r2 = true;
     */
    /* JADX WARN: Removed duplicated region for block: B:54:0x0130  */
    /* JADX WARN: Removed duplicated region for block: B:55:0x0134  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean run() {
        /*
            Method dump skipped, instructions count: 358
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.artkeeper.OnDemandDexoptJob.run():boolean");
    }

    private int dexoptPackage(String packageName, CancellationSignal cancellationSignal) {
        if (packageName == null) {
            VSlog.i(TAG, "dexopt packageName is null");
            return 30;
        }
        try {
            return DexOptHelper.dexoptPackageWithArtService(packageName, CompileScene.ReasonMapping.REASON_ON_DEMAND, "speed-profile", cancellationSignal);
        } finally {
            cancellationSignal.setOnCancelListener(null);
        }
    }

    private List<String> getDexoptPackagesAndSort() {
        List<String> packageNames = getDexoptPackagesInternal();
        if (packageNames != null) {
            return sortPackages(packageNames);
        }
        return packageNames;
    }

    private List<String> getDexoptPackagesInternal() {
        long identityToken = Binder.clearCallingIdentity();
        try {
            try {
                PackageManagerLocal.FilteredSnapshot snapshot = this.mInjector.getPackageManagerLocal().withFilteredSnapshot();
                try {
                    Stream<PackageState> packages = snapshot.getPackageStates().values().stream().filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda8
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return this.f$0.lambda$getDexoptPackagesInternal$1((PackageState) obj);
                        }
                    });
                    List<String> packageNames = (List) packages.map(new Function() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda9
                        @Override // java.util.function.Function
                        public final Object apply(Object obj) {
                            return ((PackageState) obj).getPackageName();
                        }
                    }).collect(Collectors.toList());
                    if (snapshot != null) {
                        snapshot.close();
                    }
                    return packageNames;
                } catch (Throwable th) {
                    if (snapshot != null) {
                        try {
                            snapshot.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get package names " + e);
                Binder.restoreCallingIdentity(identityToken);
                return null;
            }
        } finally {
            Binder.restoreCallingIdentity(identityToken);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getDexoptPackagesInternal$1(PackageState pkgState) {
        return canDexoptPackage(pkgState, this.mInjector.getAppHibernationManager());
    }

    private List<String> sortPackages(final List<String> packageNames) throws InterruptedException {
        final List<String> sortedPackageNames = new ArrayList<>();
        List<Pair<String, Long>> pkgFgTime = VivoBatteryStats.getInstance().getPkgFgTime();
        if (pkgFgTime != null && !pkgFgTime.isEmpty()) {
            Stream<R> map = pkgFgTime.stream().map(new Function() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return OnDemandDexoptJob.lambda$sortPackages$2((Pair) obj);
                }
            });
            Objects.requireNonNull(packageNames);
            sortedPackageNames.addAll(map.filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return packageNames.contains((String) obj);
                }
            }).toList());
            sortedPackageNames.addAll(packageNames.stream().filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda3
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return OnDemandDexoptJob.lambda$sortPackages$3(sortedPackageNames, (String) obj);
                }
            }).toList());
        } else {
            List<String> abeTopPkgs = this.mInjector.getABEAiTopPkgs(200);
            if (abeTopPkgs != null) {
                Stream<String> stream = abeTopPkgs.stream();
                Objects.requireNonNull(packageNames);
                sortedPackageNames.addAll(stream.filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda2
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return packageNames.contains((String) obj);
                    }
                }).toList());
                sortedPackageNames.addAll(packageNames.stream().filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda4
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return OnDemandDexoptJob.lambda$sortPackages$4(sortedPackageNames, (String) obj);
                    }
                }).toList());
            }
        }
        Stream<String> stream2 = sPkgsAlwaysInFront.stream();
        Objects.requireNonNull(packageNames);
        sortedPackageNames.addAll(stream2.filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda2
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return packageNames.contains((String) obj);
            }
        }).toList());
        sortedPackageNames.addAll(pkgFgTime.stream().map(new Function() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda5
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return OnDemandDexoptJob.lambda$sortPackages$5((Pair) obj);
            }
        }).filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda6
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return OnDemandDexoptJob.lambda$sortPackages$6(packageNames, sortedPackageNames, (String) obj);
            }
        }).toList());
        sortedPackageNames.addAll(packageNames.stream().filter(new Predicate() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob$$ExternalSyntheticLambda7
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return OnDemandDexoptJob.lambda$sortPackages$7(sortedPackageNames, (String) obj);
            }
        }).toList());
        return sortedPackageNames;
    }

    static /* synthetic */ String lambda$sortPackages$2(Pair pair) {
        return (String) pair.first;
    }

    static /* synthetic */ boolean lambda$sortPackages$3(List sortedPackageNames, String name) {
        return !sortedPackageNames.contains(name);
    }

    static /* synthetic */ boolean lambda$sortPackages$4(List sortedPackageNames, String name) {
        return !sortedPackageNames.contains(name);
    }

    static /* synthetic */ String lambda$sortPackages$5(Pair pair) {
        return (String) pair.first;
    }

    static /* synthetic */ boolean lambda$sortPackages$6(List packageNames, List sortedPackageNames, String name) {
        return packageNames.contains(name) && !sortedPackageNames.contains(name);
    }

    static /* synthetic */ boolean lambda$sortPackages$7(List sortedPackageNames, String name) {
        return !sortedPackageNames.contains(name);
    }

    private static boolean canDexoptPackage(PackageState pkgState, AppHibernationManager appHibernationManager) {
        if (isDexoptable(pkgState)) {
            return appHibernationManager == null || !shouldSkipDexoptDueToHibernation(pkgState, appHibernationManager);
        }
        return false;
    }

    private static boolean shouldSkipDexoptDueToHibernation(PackageState pkgState, AppHibernationManager appHibernationManager) {
        return appHibernationManager.isHibernatingGlobally(pkgState.getPackageName()) && appHibernationManager.isOatArtifactDeletionEnabled();
    }

    private static boolean isDexoptable(PackageState packageState) {
        AndroidPackage pkg;
        if (packageState.isApex() || VivoPermissionUtils.OS_PKG.equals(packageState.getPackageName()) || (pkg = packageState.getAndroidPackage()) == null) {
            return false;
        }
        if (packageState.getAppId() <= 0 && !isSdkLibrary(pkg)) {
            return false;
        }
        List<AndroidPackageSplit> splits = pkg.getSplits();
        for (int index = 0; index < splits.size(); index++) {
            if (splits.get(index).isHasCode()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSdkLibrary(AndroidPackage pkg) {
        return !TextUtils.isEmpty(pkg.getSdkLibraryName());
    }

    public static class Injector {
        private final Context mContext;
        private final PowerManager mPowerManager;
        private IAppTopUsageManager mAppTopUsageManager = null;
        private final PackageManagerLocal mPackageManagerLocal = (PackageManagerLocal) Objects.requireNonNull((PackageManagerLocal) LocalManagerRegistry.getManager(PackageManagerLocal.class));
        private final ThreadPoolExecutor mDexoptExecutor = new ThreadPoolExecutor(1, 1, 60, TimeUnit.SECONDS, new LinkedBlockingQueue());

        Injector(Context context) {
            this.mContext = context;
            this.mPowerManager = (PowerManager) Objects.requireNonNull((PowerManager) this.mContext.getSystemService(PowerManager.class));
            this.mDexoptExecutor.allowCoreThreadTimeOut(true);
        }

        public PackageManagerLocal getPackageManagerLocal() {
            return (PackageManagerLocal) Objects.requireNonNull(this.mPackageManagerLocal);
        }

        public AppHibernationManager getAppHibernationManager() {
            return (AppHibernationManager) Objects.requireNonNull((AppHibernationManager) this.mContext.getSystemService(AppHibernationManager.class));
        }

        public Context getContext() {
            return this.mContext;
        }

        public Executor getDexoptExecutor() {
            return this.mDexoptExecutor;
        }

        public PowerManager getPowerManager() {
            return (PowerManager) Objects.requireNonNull(this.mPowerManager);
        }

        public List<String> getABEAiTopPkgs(int n) throws InterruptedException {
            if (this.mAppTopUsageManager == null) {
                final CountDownLatch appTopUsageManagerConnectLatch = new CountDownLatch(1);
                Intent intent = new Intent();
                intent.setAction("com.vivo.appstatistic.AppTopUsageService");
                intent.setPackage("com.vivo.abe");
                if (this.mContext != null) {
                    this.mContext.bindServiceAsUser(intent, new ServiceConnection() { // from class: com.vivo.services.artkeeper.OnDemandDexoptJob.Injector.1
                        @Override // android.content.ServiceConnection
                        public void onServiceDisconnected(ComponentName name) {
                            Injector.this.mAppTopUsageManager = null;
                            VSlog.d(OnDemandDexoptJob.TAG, "AppTopUsageManager service disconnected.");
                        }

                        @Override // android.content.ServiceConnection
                        public void onServiceConnected(ComponentName name, IBinder service) {
                            VSlog.d(OnDemandDexoptJob.TAG, "AppTopUsageManager service connected.");
                            Injector.this.mAppTopUsageManager = IAppTopUsageManager.Stub.asInterface(service);
                            appTopUsageManagerConnectLatch.countDown();
                        }
                    }, 1, UserHandle.CURRENT);
                    try {
                        appTopUsageManagerConnectLatch.await(2L, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        VSlog.e(OnDemandDexoptJob.TAG, "Interrupted while waiting for connecting to AppTopUsageManager: " + e);
                    }
                }
            }
            if (this.mAppTopUsageManager == null) {
                return null;
            }
            try {
                List<String> aiTopPkgs = this.mAppTopUsageManager.getTopFgTimeList(n);
                return aiTopPkgs;
            } catch (Exception e2) {
                VSlog.e(OnDemandDexoptJob.TAG, "Error occured while getting top fg usage apps: " + e2);
                return null;
            }
        }
    }
}
