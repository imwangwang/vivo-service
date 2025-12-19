package com.android.server.power.stats;

import android.app.ActivityManager;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Process;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.SparseIntArray;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import com.android.server.power.stats.dev.CpuCalc;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/* loaded from: classes.dex */
public final class VivoPkgHelper {
    private static final String TAG = "VivoBatteryStats";
    private Handler mHandler;
    private PackageManager mPackageManager;
    private static final VivoPkgHelper sInstance = new VivoPkgHelper();
    private static final Map<Integer, String> mSharedMap = new HashMap();
    private static final SparseIntArray mIsolatedUid = new SparseIntArray();
    private final Map<String, PkgState> mForePkg = new HashMap();
    private final Map<Integer, UidState> mUidStates = new HashMap();
    private final IVivoProcessObserver mVivoProcessObserver = new AnonymousClass1();

    public static final class ProcessState {
        public long lastCpuTime = 0;
    }

    public static final class PkgState {
        public final String pkgName;
        public final boolean shared;
        public final int uid;
        public final UidState uidState;
        public final StateTime mState = new StateTime();
        public final Map<Integer, ProcessState> pidList = new HashMap();
        public final Map<Integer, Integer> forePid = new HashMap(1);
        public PowerUtils.DevData dev = null;
        public PowerUtils.DevPower power = null;

        public PkgState(String _pkgName, boolean _shared, UidState _uidState) {
            this.shared = _shared;
            this.pkgName = _pkgName;
            this.uid = _uidState.uid;
            this.uidState = _uidState;
            LogUtils.i("VivoBatteryStats", "Create PkgState uid = " + this.uid + ", pkgName = " + this.pkgName + ", shared = " + this.shared);
        }

        public void calcTotalPower() {
            if (this.power != null) {
                this.power.calcTotalPower();
                if (this.power.power <= 0.0d) {
                    this.power = null;
                }
            }
        }
    }

    public static final class UidState {
        public final int appId;
        public final PkgState curPkg;
        public boolean multiPkg;
        public final Map<String, PkgState> pkgList;
        public final boolean shared;
        public final int uid;

        public UidState(int _uid, String pkgName) {
            this.multiPkg = false;
            this.uid = _uid;
            this.appId = UserHandle.getAppId(this.uid);
            this.shared = VivoPkgHelper.mSharedMap.containsKey(Integer.valueOf(this.appId));
            LogUtils.i("VivoBatteryStats", "Create UidState uid = " + this.uid + ", appId = " + this.appId + ", pkgName = " + pkgName + ", shared = " + this.shared);
            if (this.shared) {
                this.pkgList = new HashMap();
                if (this.appId == 1000 && !ValidSystemMap.getInstance().containsKey(pkgName)) {
                    this.curPkg = new PkgState("com.android.settings", true, this);
                } else {
                    this.curPkg = new PkgState(pkgName, true, this);
                }
                this.pkgList.put(this.curPkg.pkgName, this.curPkg);
                if (this.pkgList.size() > 1) {
                    this.multiPkg = true;
                    LogUtils.w("VivoBatteryStats", "Create UidState uid = " + this.uid + ", appId = " + this.appId + ", pkgName = " + pkgName + ", multiPkg to true");
                    return;
                }
                return;
            }
            this.pkgList = null;
            this.curPkg = new PkgState(pkgName, false, this);
        }

        public PkgState getPkgState(final String pkgName) {
            if (this.shared) {
                PkgState pkgState = this.pkgList.get(pkgName);
                if (pkgState == null) {
                    if (this.appId != 1000 || ValidSystemMap.getInstance().containsKey(pkgName)) {
                        pkgState = this.pkgList.computeIfAbsent(pkgName, new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$UidState$$ExternalSyntheticLambda0
                            @Override // java.util.function.Function
                            public final Object apply(Object obj) {
                                return this.f$0.lambda$getPkgState$0(pkgName, (String) obj);
                            }
                        });
                        if (this.pkgList.size() > 1 && !this.multiPkg) {
                            this.multiPkg = true;
                            CpuCalc.getInstance().foreUpdateForShared(this);
                            LogUtils.w("VivoBatteryStats", "getPkgState uid = " + this.uid + ", appId = " + this.appId + ", pkgName = " + pkgName + ", multiPkg to true");
                        }
                    } else if (!this.multiPkg) {
                        this.multiPkg = true;
                        CpuCalc.getInstance().foreUpdateForShared(this);
                        LogUtils.w("VivoBatteryStats", "getPkgState uid = " + this.uid + ", appId = " + this.appId + ", pkgName = " + this.curPkg.pkgName + ", multiPkg to true");
                    }
                }
                return pkgState;
            }
            return this.curPkg;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ PkgState lambda$getPkgState$0(String pkgName, String k) {
            return new PkgState(pkgName, true, this);
        }

        public PkgState getPkgState(int pid) {
            if (this.shared && this.pkgList.size() > 1) {
                for (PkgState pkgState : this.pkgList.values()) {
                    if (pkgState != null && pkgState.pidList.containsKey(Integer.valueOf(pid))) {
                        return pkgState;
                    }
                }
                return null;
            }
            return this.curPkg;
        }
    }

    public Map<String, PkgState> getForePkgList() {
        return this.mForePkg;
    }

    public Map<Integer, UidState> getAllUidState() {
        return this.mUidStates;
    }

    public UidState getUidState(int _uid) {
        final String pkgName;
        final int uid = mapUid(_uid);
        UidState uidState = this.mUidStates.get(Integer.valueOf(uid));
        return (uidState != null || uid < 1000 || (pkgName = getNameForUid(uid)) == null) ? uidState : this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda4
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return VivoPkgHelper.lambda$getUidState$0(uid, pkgName, (Integer) obj);
            }
        });
    }

    static /* synthetic */ UidState lambda$getUidState$0(int uid, String pkgName, Integer k) {
        return new UidState(uid, pkgName);
    }

    public UidState getUidState(int _uid, final String pkgName) {
        final int uid = mapUid(_uid);
        return this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda5
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return VivoPkgHelper.lambda$getUidState$1(uid, pkgName, (Integer) obj);
            }
        });
    }

    static /* synthetic */ UidState lambda$getUidState$1(int uid, String pkgName, Integer k) {
        return new UidState(uid, pkgName);
    }

    public UidState getUidStateOrNull(int uid) {
        return this.mUidStates.get(Integer.valueOf(mapUid(uid)));
    }

    public void notePackageInstalled(String pkgName) throws PackageManager.NameNotFoundException {
        addSharedUid(pkgName);
    }

    public void addIsolatedUid(int isolatedUid, int ownerUid) {
        mIsolatedUid.put(isolatedUid, ownerUid);
        LogUtils.i("VivoBatteryStats", "addIsolatedUid isolatedUid = " + isolatedUid + ", ownerUid = " + ownerUid);
    }

    public void notePkgFrozen(int _uid, final String pkgName) {
        if (_uid < 1000) {
            return;
        }
        final int uid = mapUid(_uid);
        UidState uidState = this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda6
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return VivoPkgHelper.lambda$notePkgFrozen$2(uid, pkgName, (Integer) obj);
            }
        });
        PkgState pkgState = uidState.getPkgState(pkgName);
        if (pkgState != null && !pkgState.mState.isFrozen) {
            pkgState.mState.isFrozen = true;
            StateTime.updateStateTime(pkgState);
            LogUtils.i("VivoBatteryStats", "notePkgFrozen uid = " + uid + ", pkgName = " + pkgName);
        }
    }

    static /* synthetic */ UidState lambda$notePkgFrozen$2(int uid, String pkgName, Integer k) {
        return new UidState(uid, pkgName);
    }

    public void notePkgUnFrozen(int uid, String pkgName) {
        PkgState pkgState;
        if (uid < 1000) {
            return;
        }
        int uid2 = mapUid(uid);
        UidState uidState = this.mUidStates.get(Integer.valueOf(uid2));
        if (uidState != null && (pkgState = uidState.getPkgState(pkgName)) != null && pkgState.mState.isFrozen) {
            pkgState.mState.isFrozen = false;
            StateTime.updateStateTime(pkgState);
            LogUtils.i("VivoBatteryStats", "notePkgUnFrozen uid = " + uid2 + ", pkgName = " + pkgName);
        }
    }

    public void removeIsolatedUid(int isolatedUid) {
        int idx = mIsolatedUid.indexOfKey(isolatedUid);
        if (idx >= 0) {
            int ownerUid = mIsolatedUid.valueAt(idx);
            mIsolatedUid.removeAt(idx);
            LogUtils.w("VivoBatteryStats", "removeIsolatedUid isolatedUid = " + isolatedUid + ", ownerUid = " + ownerUid);
        }
    }

    public void init(Handler handler, boolean screenOn) {
        if (handler == null) {
            return;
        }
        this.mHandler = handler;
        StateTime.mScreenOn = screenOn;
        Context context = VivoBatteryStats.getInstance().getContext();
        this.mPackageManager = context.getPackageManager();
        initSharedUid(context);
        startProcessObserver();
        initAllProcess(context);
        StateTime.initPkgStateTime(this.mUidStates);
        LogUtils.w("VivoBatteryStats", "VivoPkgHelper init screenOn = " + screenOn + ", fore = " + this.mForePkg.keySet());
    }

    public static VivoPkgHelper getInstance() {
        return sInstance;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notePkgForeground(final int uid, int pid, final String pkgName) {
        if (uid < 1000) {
            return;
        }
        UidState uidState = this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda0
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return VivoPkgHelper.lambda$notePkgForeground$3(uid, pkgName, (Integer) obj);
            }
        });
        PkgState pkgState = uidState.getPkgState(pkgName);
        if (pkgState == null || pkgState.forePid.containsKey(Integer.valueOf(pid))) {
            return;
        }
        pkgState.forePid.put(Integer.valueOf(pid), Integer.valueOf(pid));
        if (pkgState.forePid.size() == 1) {
            pkgState.mState.isProcessFg = true;
            StateTime.updateStateTime(pkgState);
            this.mForePkg.put(pkgName + uid, pkgState);
            LogUtils.i("VivoBatteryStats", "notePkgForeground " + this.mForePkg.keySet() + ", uid = " + uid + ", pid = " + pid + ", pkgName = " + pkgName);
            return;
        }
        LogUtils.d("VivoBatteryStats", "notePkgForeground uid = " + uid + ", pid = " + pid + ", pkgName = " + pkgName);
    }

    static /* synthetic */ UidState lambda$notePkgForeground$3(int uid, String pkgName, Integer k) {
        return new UidState(uid, pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notePkgBackground(int uid, int pid, String pkgName) {
        PkgState pkgState;
        UidState uidState = this.mUidStates.get(Integer.valueOf(uid));
        if (uidState != null && (pkgState = uidState.getPkgState(pkgName)) != null) {
            pkgState.forePid.remove(Integer.valueOf(pid));
            if (pkgState.forePid.size() == 0) {
                pkgState.mState.isProcessFg = false;
                StateTime.updateStateTime(pkgState);
                this.mForePkg.remove(pkgName + uid, pkgState);
                LogUtils.i("VivoBatteryStats", "notePkgBackground " + this.mForePkg.keySet() + ", uid = " + uid + ", pid = " + pid + ", pkgName = " + pkgName);
                return;
            }
        }
        LogUtils.d("VivoBatteryStats", "notePkgBackground uid = " + uid + ", pid = " + pid + ", pkgName = " + pkgName);
    }

    /* renamed from: com.android.server.power.stats.VivoPkgHelper$1, reason: invalid class name */
    class AnonymousClass1 extends IVivoProcessObserver.Stub {
        AnonymousClass1() {
        }

        public void onForegroundActivitiesChanged(final int pid, final int uid, final boolean foreground, final String packageName, String processName, ComponentName cpn) {
            VivoPkgHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.power.stats.VivoPkgHelper$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onForegroundActivitiesChanged$0(foreground, uid, pid, packageName);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onForegroundActivitiesChanged$0(boolean foreground, int uid, int pid, String packageName) {
            if (foreground) {
                VivoPkgHelper.this.notePkgForeground(VivoPkgHelper.mapUid(uid), pid, packageName);
            } else {
                VivoPkgHelper.this.notePkgBackground(VivoPkgHelper.mapUid(uid), pid, packageName);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(final int pid, final int uid, final String packageName, String processName) {
            VivoPkgHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.power.stats.VivoPkgHelper$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onProcessDied$1(uid, packageName, pid);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onProcessDied$1(int uid, String packageName, int pid) {
            PkgState pkgState;
            UidState uidState = (UidState) VivoPkgHelper.this.mUidStates.get(Integer.valueOf(VivoPkgHelper.mapUid(uid)));
            if (uidState == null || (pkgState = uidState.getPkgState(packageName)) == null) {
                return;
            }
            if (pkgState.pidList.size() > 0) {
                pkgState.pidList.remove(Integer.valueOf(pid));
                if (pkgState.pidList.size() == 0) {
                    StateTime.updateStateTime(pkgState);
                }
                LogUtils.d("VivoBatteryStats", "noteProcessDied " + pkgState.pidList.keySet() + ", pkgName = " + pkgState.pkgName);
            }
            if (pkgState.forePid.size() > 0) {
                pkgState.forePid.remove(Integer.valueOf(pid));
                if (pkgState.forePid.size() == 0) {
                    pkgState.mState.isProcessFg = false;
                    StateTime.updateStateTime(pkgState);
                    VivoPkgHelper.this.mForePkg.remove(packageName + uidState.uid, pkgState);
                    LogUtils.i("VivoBatteryStats", "noteProcessDied for Background " + VivoPkgHelper.this.mForePkg.keySet() + ", uid = " + uidState.uid + ", pkgName = " + packageName + ", pid = " + pid);
                }
            }
        }

        public void onProcessCreated(final int pid, final int uid, final String packageName, final String processName) {
            if (uid < 1000) {
                return;
            }
            VivoPkgHelper.this.mHandler.post(new Runnable() { // from class: com.android.server.power.stats.VivoPkgHelper$1$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onProcessCreated$3(uid, packageName, pid, processName);
                }
            });
        }

        static /* synthetic */ UidState lambda$onProcessCreated$2(int uid, String packageName, Integer k) {
            return new UidState(VivoPkgHelper.mapUid(uid), packageName);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onProcessCreated$3(final int uid, final String packageName, int pid, String processName) {
            UidState uidState = (UidState) VivoPkgHelper.this.mUidStates.computeIfAbsent(Integer.valueOf(VivoPkgHelper.mapUid(uid)), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$1$$ExternalSyntheticLambda2
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return VivoPkgHelper.AnonymousClass1.lambda$onProcessCreated$2(uid, packageName, (Integer) obj);
                }
            });
            PkgState pkgState = uidState.getPkgState(packageName);
            if (pkgState != null) {
                pkgState.pidList.put(Integer.valueOf(pid), new ProcessState());
                if (pkgState.pidList.size() == 1) {
                    StateTime.updateStateTime(pkgState);
                }
                LogUtils.d("VivoBatteryStats", "noteProcessCreate " + pkgState.pidList.keySet() + ", uid = " + uidState.uid + ", pkgName = " + packageName + ", pid = " + pid + ", processName = " + processName);
            }
        }
    }

    private void startProcessObserver() {
        try {
            IActivityManager am = ActivityManager.getService();
            am.registerVivoProcessObserver(this.mVivoProcessObserver, 13);
            LogUtils.w("VivoBatteryStats", "startProcessObserver for stats");
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", " startProcessObserver failed" + e, System.currentTimeMillis(), "init");
        }
    }

    private void addSharedUid(final String pkgName) throws PackageManager.NameNotFoundException {
        if (this.mPackageManager == null) {
            return;
        }
        try {
            final int uid = getPackageUid(this.mPackageManager, pkgName);
            if (uid < 1000) {
                return;
            }
            PackageInfo info = this.mPackageManager.getPackageInfo(pkgName, 4096);
            if (info != null && info.sharedUserId != null && ((uid >= 10000 || uid == 1000) && !mSharedMap.containsKey(Integer.valueOf(uid)))) {
                mSharedMap.put(Integer.valueOf(uid), pkgName);
                LogUtils.w("VivoBatteryStats", "addSharedUid ok uid = " + uid + ", pkgName = " + pkgName);
            }
            UidState uidState = this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda2
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return VivoPkgHelper.lambda$addSharedUid$4(uid, pkgName, (Integer) obj);
                }
            });
            uidState.getPkgState(pkgName);
        } catch (Exception e) {
        }
    }

    static /* synthetic */ UidState lambda$addSharedUid$4(int uid, String pkgName, Integer k) {
        return new UidState(uid, pkgName);
    }

    private void initAllProcess(Context context) {
        final int uid;
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(VivoFirewall.TYPE_ACTIVITY);
            List<ActivityManager.RunningAppProcessInfo> appProcessList = am.getRunningAppProcesses();
            for (final ActivityManager.RunningAppProcessInfo appProcess : appProcessList) {
                if (appProcess.pkgList != null && appProcess.pkgList.length != 0 && appProcess.pkgList[0] != null && (uid = mapUid(appProcess.uid)) >= 1000) {
                    UidState uidState = this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda3
                        @Override // java.util.function.Function
                        public final Object apply(Object obj) {
                            return VivoPkgHelper.lambda$initAllProcess$5(uid, appProcess, (Integer) obj);
                        }
                    });
                    PkgState pkgState = uidState.getPkgState(appProcess.pkgList[0]);
                    if (pkgState == null) {
                        if (uidState.uid >= 1000) {
                            LogUtils.d("VivoBatteryStats", "initAllProcess no match, uid = " + uidState.uid + ", pkg = " + appProcess.pkgList[0] + ", pid = " + appProcess.pid);
                        }
                    } else {
                        pkgState.pidList.put(Integer.valueOf(appProcess.pid), new ProcessState());
                        LogUtils.d("VivoBatteryStats", "initAllProcess uid = " + uidState.uid + ", processName = " + appProcess.processName + ", pkgName = " + pkgState.pkgName + ", pid = " + appProcess.pid);
                        if (appProcess.isFocused) {
                            pkgState.forePid.put(Integer.valueOf(appProcess.pid), Integer.valueOf(appProcess.pid));
                            if (pkgState.forePid.size() == 1) {
                                pkgState.mState.isProcessFg = true;
                                this.mForePkg.put(pkgState.pkgName + pkgState.uid, pkgState);
                                LogUtils.w("VivoBatteryStats", "initAllProcess Foreground " + this.mForePkg.keySet() + ", pid = " + appProcess.pid);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", " initAllProcess failed" + e, System.currentTimeMillis(), "init");
        }
    }

    static /* synthetic */ UidState lambda$initAllProcess$5(int uid, ActivityManager.RunningAppProcessInfo appProcess, Integer k) {
        return new UidState(uid, appProcess.pkgList[0]);
    }

    private void initSharedUid(Context context) {
        try {
            mSharedMap.put(1000, "com.android.settings");
            PackageManager packageManager = context.getPackageManager();
            List<PackageInfo> packageList = packageManager.getInstalledPackages(4096);
            for (final PackageInfo packageInfo : packageList) {
                final int uid = getPackageUid(packageManager, packageInfo.packageName);
                if (uid >= 1000) {
                    if (packageInfo.sharedUserId != null && ((uid >= 10000 || (uid == 1000 && ValidSystemMap.getInstance().containsKey(packageInfo.packageName))) && !mSharedMap.containsKey(Integer.valueOf(uid)))) {
                        mSharedMap.put(Integer.valueOf(uid), packageInfo.packageName);
                        LogUtils.w("VivoBatteryStats", "initSharedUid pkgName = " + packageInfo.packageName + ", shared = " + packageInfo.sharedUserId + ", uid = " + uid);
                    }
                    UidState uidState = this.mUidStates.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.power.stats.VivoPkgHelper$$ExternalSyntheticLambda1
                        @Override // java.util.function.Function
                        public final Object apply(Object obj) {
                            return VivoPkgHelper.lambda$initSharedUid$6(uid, packageInfo, (Integer) obj);
                        }
                    });
                    uidState.getPkgState(packageInfo.packageName);
                }
            }
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", "addSharedUid initSharedUid error:" + e, System.currentTimeMillis(), "init");
        }
    }

    static /* synthetic */ UidState lambda$initSharedUid$6(int uid, PackageInfo packageInfo, Integer k) {
        return new UidState(uid, packageInfo.packageName);
    }

    private int getPackageUid(PackageManager packageManager, String pkgName) {
        try {
            return packageManager.getPackageUid(pkgName, 0);
        } catch (Exception e) {
            return -1;
        }
    }

    private String getNameForUid(int uid) {
        try {
            return this.mPackageManager.getNameForUid(uid);
        } catch (Exception e) {
            LogUtils.e("VivoBatteryStats", uid + " getNameForUid error:" + e, System.currentTimeMillis(), "info");
            return null;
        }
    }

    public static int mapUid(int uid) {
        if (Process.isSdkSandboxUid(uid)) {
            return Process.getAppUidForSdkSandboxUid(uid);
        }
        return mIsolatedUid.get(uid, uid);
    }

    public void noteScreenState(boolean on) {
        StateTime.mScreenOn = on;
        for (PkgState pkgState : this.mForePkg.values()) {
            if (pkgState != null) {
                StateTime.updateStateTime(pkgState);
            }
        }
    }

    public static final class StateTime {
        private static final int STATE_BG = 2;
        private static final int STATE_EM = 0;
        private static final int STATE_FG = 1;
        private static final String[] sTags = {"em", "fg", "bg"};
        public static int mForegroundCnt = 0;
        public static boolean mScreenOn = true;
        public int state = 0;
        public boolean isFg = false;
        public long foregroundTime = 0;
        public long backgroundTime = 0;
        public long lastStateTime = -1;
        public boolean isFrozen = false;
        public boolean isProcessFg = false;

        public long readDeltaForeTime(long upTime) {
            if (this.state == 1) {
                this.foregroundTime += upTime - this.lastStateTime;
                this.lastStateTime = upTime;
            }
            long upTime2 = this.foregroundTime;
            this.foregroundTime = 0L;
            return upTime2;
        }

        public boolean isEmpty() {
            return this.state == 0;
        }

        public long readDeltaBackTime(long upTime) {
            if (this.state == 2) {
                this.backgroundTime += upTime - this.lastStateTime;
                this.lastStateTime = upTime;
            }
            long upTime2 = this.backgroundTime;
            this.backgroundTime = 0L;
            return upTime2;
        }

        public long getTotalActiveTime(long upTime) {
            if (this.state == 1 || this.state == 2) {
                return ((this.backgroundTime + this.foregroundTime) + upTime) - this.lastStateTime;
            }
            return this.backgroundTime + this.foregroundTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static void initPkgStateTime(Map<Integer, UidState> uidStateMap) {
            long upTime = SystemClock.uptimeMillis();
            for (UidState uidState : uidStateMap.values()) {
                if (uidState != null) {
                    boolean z = false;
                    if (uidState.multiPkg) {
                        for (PkgState pkgState : uidState.pkgList.values()) {
                            if (pkgState != null) {
                                pkgState.mState.lastStateTime = upTime;
                                pkgState.mState.state = getPkgStateState(pkgState);
                                pkgState.mState.isFg = pkgState.mState.state == 1 && mScreenOn;
                            }
                        }
                    } else {
                        uidState.curPkg.mState.lastStateTime = upTime;
                        uidState.curPkg.mState.state = getPkgStateState(uidState.curPkg);
                        StateTime stateTime = uidState.curPkg.mState;
                        if (uidState.curPkg.mState.state == 1 && mScreenOn) {
                            z = true;
                        }
                        stateTime.isFg = z;
                    }
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static void updateStateTime(PkgState pkgState) {
            int state = getPkgStateState(pkgState);
            if (state != pkgState.mState.state) {
                long upTime = SystemClock.uptimeMillis();
                if (pkgState.mState.state == 1) {
                    pkgState.mState.foregroundTime += upTime - pkgState.mState.lastStateTime;
                } else if (pkgState.mState.state == 2) {
                    pkgState.mState.backgroundTime += upTime - pkgState.mState.lastStateTime;
                }
                pkgState.mState.state = state;
                pkgState.mState.lastStateTime = upTime;
                boolean isFg = state == 1;
                if (isFg != pkgState.mState.isFg) {
                    CalcControl.getInstance().noteBeforePkgSwitch(pkgState, upTime);
                    if (isFg) {
                        mForegroundCnt++;
                    } else if (mForegroundCnt > 0) {
                        mForegroundCnt--;
                    }
                    pkgState.mState.isFg = isFg;
                }
                LogUtils.i("VivoBatteryStats", pkgState.pkgName + ", uid = " + pkgState.uid + ", state to " + sTags[state] + ", mForegroundCnt = " + mForegroundCnt + ", isFg = " + pkgState.mState.isFg);
            }
        }

        private static int getPkgStateState(PkgState pkgState) {
            return pkgState.mState.isProcessFg ? mScreenOn ? 1 : 2 : (pkgState.pidList.size() <= 0 || pkgState.mState.isFrozen) ? 0 : 2;
        }
    }

    public void dump(PrintWriter pw) {
        pw.println("VivoPkgHelper:");
        pw.println("FORE: " + this.mForePkg.keySet());
        pw.println("ALL PKG:");
        long curTime = SystemClock.elapsedRealtime();
        for (UidState uidState : this.mUidStates.values()) {
            if (uidState.multiPkg && uidState.pkgList != null) {
                for (PkgState pkgState : uidState.pkgList.values()) {
                    pw.println(dumpPkg(pkgState, curTime));
                }
            } else {
                pw.println(dumpPkg(uidState.curPkg, curTime));
            }
        }
        pw.println("System List:" + ValidSystemMap.getInstance().toString());
    }

    private String dumpPkg(PkgState pkgState, long curTime) {
        String str = "PKG: " + pkgState.pkgName + ", uid = " + pkgState.uid;
        if (pkgState.forePid.size() > 0) {
            str = str + ", forePid = " + pkgState.forePid.keySet();
        }
        if (pkgState.pidList.size() > 0) {
            str = str + ", pid = " + pkgState.pidList.keySet();
        }
        if (pkgState.shared) {
            str = str + ", shared = true";
        }
        if (pkgState.uidState.multiPkg) {
            str = str + ", multiPkg = true";
        }
        if (pkgState.dev != null) {
            if (pkgState.dev.audioWatch != null) {
                long time = pkgState.dev.audioWatch.getTotalTime(curTime);
                if (time > 0) {
                    str = str + ", audio = " + time;
                }
            }
            if (pkgState.dev.cameraWatch != null) {
                long time2 = pkgState.dev.cameraWatch.getTotalTime(curTime);
                if (time2 > 0) {
                    str = str + ", camera = " + time2;
                }
            }
            if (pkgState.dev.gpsWatch != null) {
                long time3 = pkgState.dev.gpsWatch.getTotalTime(curTime);
                return time3 > 0 ? str + ", gps = " + time3 : str;
            }
            return str;
        }
        return str;
    }
}
